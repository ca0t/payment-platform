package com.pay.service.pay;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.pay.channel.ChannelResult;
import com.pay.channel.PayRequest;
import com.pay.adapter.ChannelRegistry;
import com.pay.domain.entity.PlatformBillPaymentSessionDO;
import com.pay.domain.entity.PlatformBindCardDO;
import com.pay.domain.entity.PlatformOpLogDO;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.domain.enums.action.PayNextAction;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import com.pay.domain.enums.status.CardStatus;
import com.pay.domain.enums.type.OpLogType;
import com.pay.domain.enums.type.OpType;
import com.pay.exception.PaymentException;
import com.pay.idempotent.PlatformIdempotentService;
import com.pay.mapper.*;
import com.pay.oplog.PlatformOpLogService;
import com.pay.router.PlatformPaymentRouter;
import com.pay.service.support.PlatformBaseService;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.result.PlatformResultProcessor;
import com.pay.service.result.PlatformResultSideEffectService;
import com.pay.service.pay.command.*;
import com.pay.service.pay.result.PayResult;
import com.pay.util.PlatformOrderNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static com.pay.idempotent.IdempotentKeyGenerator.buildPayIdempotentKey;
import static com.pay.util.PlatformValueUtils.isBlank;

/**
 * 支付应用服务 —— 支付中台核心职责。
 *
 * <p>系统边界：
 * <ul>
 *   <li>上层传入：bizOrderNo + amount + channelCode（或 billType）+ userCardId + notifyUrl</li>
 *   <li>本系统负责：调通道 → 处理同步结果 → 注册补偿 → 处理回调 → 推进状态 → 通知上层</li>
 *   <li>本系统不管：这笔钱在业务上的含义、累计金额、账单是否付清</li>
 * </ul>
 *
 * <p>幂等设计：
 * <ul>
 *   <li>{@code initiatePay} 以 {@code "pay:{bizBillNo}"} 为幂等 key，防止上游重试或并发提交创建多条 payOrder。</li>
 *   <li>首次请求：幂等标记写入（REQUIRES_NEW 独立事务），创建流水正常执行。</li>
 *   <li>重复请求：返回失败 PayResult，不创建重复流水。</li>
 *   <li>支付失败后：调用 {@code idempotentService.clear()} 清除标记，允许业务重新发起。</li>
 *   <li>支付成功/PENDING：保留标记，禁止重复发起。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformPaymentService extends PlatformBaseService {

	/** 支付单超时时长，超时后自动关单 */
	private static final Duration PAY_TTL = Duration.ofMinutes(15);
	public static final String CANCEL_FAIL_CODE_EXPIRED = "PAY_EXPIRED";
	private static final String CANCEL_FAIL_MSG_EXPIRED = "超时关闭";

	private final ChannelRegistry                       channelRegistry;
	private final PlatformPaymentRouter                 router;
	private final PlatformResultProcessor               platformResultProcessor;
	private final PlatformResultSideEffectService       platformResultSideEffectService;
	private final PlatformOrderNoGenerator              orderNoGen;
	private final PlatformOpLogService                  platformOpLogService;
	private final PlatformIdempotentService             idempotentService;
	private final PlatformPayOrderMapper                platformPayOrderMapper;
	private final PlatformOpLogMapper                   platformOpLogMapper;
	private final PlatformBillPaymentSessionMapper      sessionMapper;
	private final PlatformBindCardMapper                userCardMapper;

	// ─── 公开接口 ──────────────────────────────────────────────────────────

	/**
	 * 发起支付（主入口）。
	 *
	 * <p>执行流程：
	 * <ol>
	 *   <li>取消同一账单下已超时的短信支付单，防止挂单阻塞</li>
	 *   <li>通过路由引擎确定通道和支付模式（直接扣款 / 短信 / 收银台跳转）</li>
	 *   <li>Redis 幂等抢占，重复请求直接返回失败</li>
	 *   <li>加载绑卡协议号（直接扣款场景必需）</li>
	 *   <li>创建或恢复账单会话</li>
	 *   <li>落支付流水，调用 Adapter 发起支付</li>
	 *   <li>驱动状态机，执行副作用（注册补偿/通知）</li>
	 *   <li>支付明确失败时清除幂等标记，允许业务重试</li>
	 * </ol>
	 *
	 * @param cmd 发起支付命令，包含账单号、金额、通道、用户卡 ID 等
	 * @return 支付结果，含 payNo、status、nextAction 等
	 */
	@Transactional
	public PayResult initiatePay(InitiatePayCmd cmd) {
		cancelExpiredSmsPays(cmd.getBizBillNo());

		// 1. 确定通道和支付模式
		PlatformPaymentRouter.RouteDecision decision = routePayRequest(cmd);

		String idempotentKey = buildPayIdempotentKey(cmd.getBizPayNo(), cmd.getBizBillNo());
		String idempotentBizNo = isBlank(cmd.getBizPayNo()) ? cmd.getBizBillNo() : cmd.getBizPayNo();
		if (!idempotentService.tryMark(idempotentKey,idempotentBizNo)) {
			log.info("[platform] [PaymentService] 拦截重复支付请求: bizBillNo={}", cmd.getBizBillNo());
			return PayResult.fromStored(
					cmd.getBizPayNo() == null ? cmd.getBizBillNo() : cmd.getBizPayNo(),
					ChannelResult.Status.FAILED,
					PayNextAction.NONE,
					cmd.isForceDeduct(),
					"重复支付请求");
		}

		// 2. 获取绑卡协议号
		PlatformBindCardDO authCard = loadActiveAuthCard(cmd.getUserCardId(), cmd.getUserId());

		// 3. 创建/更新账单会话（保证幂等：同一 bizBillNo 只创建一次）
		ensureBillSession(cmd);

		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(decision.getChannelCode());
		String notifyUrl = StringUtils.defaultIfBlank(
				cmd.getNotifyUrl(),
				ac.getConfig().getPayCallbackUrl() + ac.getConfig().getChannelCode()
		);

		// 4. 创建支付流水
		String payNo = orderNoGen.generatePayNo();
		PlatformPayOrderDO payOrder = buildPayOrder(payNo, cmd, decision, notifyUrl);
		platformPayOrderMapper.insert(payOrder);
		long logId = saveLog(payNo, OpLogType.PAY_INIT, decision.getChannelCode(), cmd, cmd.getOperatorUserId());

		// 5. 调用 Adapter 发起支付
		PayRequest payRequest = PayRequest.builder()
				.payNo(payNo)
				.bizOrderNo(cmd.getBizOrderNo())
				.userId(cmd.getUserId())
				.amount(cmd.getAmount())
				.channelCode(decision.getChannelCode())
				.payMode(decision.getPayMode())
				.authCode(authCard != null ? authCard.getAuthCodeEnc() : "")
				.payOrderSnapshot(buildPayOrderSnapshot(payOrder, cmd.getSubject()))
				.bindCardSnapshot(buildBindCardSnapshot(authCard))
				.notifyUrl(notifyUrl)
				.subject(cmd.getSubject())
				.clientIp(cmd.getClientIp())
				.extra(cmd.getExtra())
				.config(ac.getConfig())
				.logId(logId)
				.remark(cmd.getRemark())
				.build();

		ChannelResult channelResult = execute(logId, () -> ac.getAdapter().initiatePay(payRequest));

		// 6. 驱动状态机，执行副作用
		PlatformProcessResult platformProcessResult = platformResultProcessor.processPayResult(payNo, channelResult);
		platformResultSideEffectService.apply(platformProcessResult, channelResult);

		// 7. 支付明确失败时清除幂等标记，允许业务重新发起
		//    SUCCESS / PENDING / NEED_CONFIRM 保留标记，禁止重复发起
		if (channelResult.getStatus() == ChannelResult.Status.FAILED) {
			idempotentService.clear(idempotentKey);
			log.info("[platform] [PaymentService] 支付失败，已清除幂等标记以允许重试: bizBillNo={}", cmd.getBizBillNo());
		}

		log.info("[platform] [PaymentService] 发起支付: payNo={}, channel={}, mode={}, status={}",
				payNo, decision.getChannelCode(), decision.getPayMode(), channelResult.getStatus());

		return PayResult.from(payNo, channelResult, decision.isForceDeduct());
	}

	/**
	 * 短信验证码确认支付。
	 *
	 * <p>仅适用于 {@code PayMode.SMS_PAY} 场景，在用户输入验证码后调用。
	 * 若支付单已超时（5 分钟）或状态不在 {@code INPUT_CODE}，抛出业务异常。
	 * 确认失败（如验证码错误）会清除幂等标记，允许用户重新发起整笔支付。
	 *
	 * @param cmd 确认支付命令，包含 payNo、smsCode、userId
	 * @return 支付结果
	 */
	@Transactional
	public PayResult confirmPay(ConfirmPayCmd cmd) {
		PlatformPayOrderDO payOrder = platformPayOrderMapper.selectByPayNo(cmd.getPayNo())
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "PayOrder not found: " + cmd.getPayNo()));
		ensurePayOwnerMatched(payOrder, cmd.getUserId(), "支付单不属于当前用户，禁止确认");
		if (expirePayIfNecessary(payOrder)) {
			throw new PaymentException("PAY_EXPIRED", "支付超过5分钟未确认，已自动取消，请重新发起支付");
		}

		long logId = saveLog(cmd.getPayNo(), OpLogType.PAY_CONFIRM, payOrder.getChannelCode(), cmd, cmd.getOperatorUserId());

		if (!Objects.equals(ChannelResult.Status.PROCESSING, payOrder.getStatus())
				|| !Objects.equals(PayNextAction.INPUT_CODE, payOrder.getAction())) {
			throw new PaymentException("INVALID_STATE",
					"当前支付状态不在 INPUT_CODE: " + payOrder.getStatus() + "/" + payOrder.getAction());
		}

		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(payOrder.getChannelCode());
		PlatformBindCardDO authCard = loadActiveAuthCardIfPresent(payOrder.getUserCardId(), payOrder.getUserId());
		PayRequest req = PayRequest.builder()
				.payNo(cmd.getPayNo())
				.channelCode(payOrder.getChannelCode())
				.smsCode(cmd.getSmsCode())
				.channelTraceNo(payOrder.getChannelTraceNo())
				.amount(payOrder.getThisAmount())
				.userId(cmd.getUserId())
				.authCode(authCard != null ? authCard.getAuthCodeEnc() : null)
				.payOrderSnapshot(buildPayOrderSnapshot(payOrder, null))
				.bindCardSnapshot(buildBindCardSnapshot(authCard))
				.logId(logId)
				.config(ac.getConfig())
				.extra(cmd.getExtra())
				.build();

		ChannelResult channelResult = execute(logId, () -> ac.getAdapter().confirmPay(req));

		PlatformProcessResult platformProcessResult = platformResultProcessor.processPayResult(cmd.getPayNo(), channelResult);
		platformResultSideEffectService.apply(platformProcessResult, channelResult);

		// 确认失败（如验证码错误）：清除幂等标记，允许用户重新发起整笔支付
		if (channelResult.getStatus() == ChannelResult.Status.FAILED
				&& !isBlank(payOrder.getBizBillNo())) {
			idempotentService.clear(buildPayIdempotentKey(payOrder.getBizPayNo(), payOrder.getBizBillNo()));
		}

		log.info("[platform] [PaymentService] 确认支付: payNo={}, status={}", cmd.getPayNo(), channelResult.getStatus());
		return PayResult.from(cmd.getPayNo(), channelResult);
	}

	/**
	 * 业务主动取消支付。
	 *
	 * <p>兼容两类场景：
	 * <ul>
	 *   <li>通道已实现 cancelPay：先调通道，再按结果收口</li>
	 *   <li>通道暂未实现 cancelPay：回退到中台本地关单逻辑，避免 API 不可用</li>
	 * </ul>
	 *
	 * @param cmd 取消支付命令，包含 payNo、userId、cancelReason
	 * @return 取消结果
	 */
	@Transactional
	public PayResult cancelPay(CancelPayCmd cmd) {
		PlatformPayOrderDO payOrder = platformPayOrderMapper.selectByPayNo(cmd.getPayNo())
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "支付流水不存在: " + cmd.getPayNo()));
		ensurePayCancelable(payOrder, cmd.getUserId());

		String cancelReason = defaultCancelReason(cmd.getReason());
		long logId = platformOpLogService.logBizRequest(cmd.getPayNo(), OpLogType.PAY_CANCEL,
				OpLogSourceMode.BUSINESS, payOrder.getChannelCode(), cmd,
				cmd.getOperatorUserId() == null ? null : cmd.getOperatorUserId());

		ChannelResult channelResult;
		if (supportsChannelCancel(payOrder.getChannelCode())) {
			// 通道支持取消：先调通道接口撤销扣款指令，成功后再本地关单（保持双端一致）
			ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(payOrder.getChannelCode());
			PlatformBindCardDO authCard = loadActiveAuthCardIfPresent(payOrder.getUserCardId(), payOrder.getUserId());
			PayRequest req = PayRequest.builder()
					.payNo(payOrder.getPayNo())
					.bizOrderNo(payOrder.getBizOrderNo())
					.userId(cmd.getUserId())
					.amount(payOrder.getThisAmount())
					.channelCode(payOrder.getChannelCode())
					.payMode(payOrder.getPayMode())
					.channelTraceNo(payOrder.getChannelTraceNo())
					.notifyUrl(payOrder.getNotifyUrl())
					.authCode(authCard != null ? authCard.getAuthCodeEnc() : null)
					.payOrderSnapshot(buildPayOrderSnapshot(payOrder, null))
					.bindCardSnapshot(buildBindCardSnapshot(authCard))
					.logId(logId)
					.config(ac.getConfig())
					.extra(java.util.Collections.singletonMap("cancelReason", cancelReason))
					.extra(cmd.getExtra())
					.build();
			channelResult = execute(logId, () -> ac.getAdapter().cancelPay(req));
			if (channelResult.getStatus() == ChannelResult.Status.SUCCESS) {
				return PayResult.from(payOrder.getPayNo(), closePayByBusiness(payOrder,
						"PAY_CANCELLED", cancelReason));
			}
			return PayResult.from(payOrder.getPayNo(), channelResult);
		}

		// 通道不支持取消：直接本地关单
		channelResult = closePayByBusiness(payOrder, "PAY_CANCELLED", cancelReason);
		platformOpLogService.logChannelResponse(logId, channelResult, 0L);
		log.info("[platform] [PaymentService] 通道未实现取消能力，回退本地关单: payNo={}, channel={}",
				payOrder.getPayNo(), payOrder.getChannelCode());
		return PayResult.from(payOrder.getPayNo(), channelResult);
	}

	/**
	 * 主动查询支付结果。
	 *
	 * <p>终态支付单直接返回本地状态；PROCESSING 状态的支付单调用通道查询接口，
	 * 结果交由状态机推进。微信/支付宝跳转场景会附带 redirectUrl / jsApiParams。
	 *
	 * @param cmd 查询命令，包含 payNo、userId
	 * @return 支付结果
	 */
	@Transactional
	public PayResult queryPay(QueryPayCmd cmd) {
		PlatformPayOrderDO payOrder = platformPayOrderMapper.selectByPayNo(cmd.getPayNo())
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "支付流水不存在: " + cmd.getPayNo()));
		ensurePayReadable(payOrder, cmd.getUserId());
		// 短信确认场景：前端主动查询时直接返回 INPUT_CODE，不需要再调通道
		if (Objects.equals(ChannelResult.Status.PROCESSING, payOrder.getStatus())
				&& Objects.equals(PayNextAction.INPUT_CODE, payOrder.getAction())) {
			return PayResult.fromStored(payOrder.getPayNo(), payOrder.getStatus(), payOrder.getAction(),
					payOrder.getForceDeduct(), "请输入短信验证码");
		}

		long logId = saveLog(cmd.getPayNo(), OpLogType.PAY_QUERY, payOrder.getChannelCode(), cmd, cmd.getOperatorUserId());
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(payOrder.getChannelCode());
		PlatformBindCardDO authCard = loadActiveAuthCardIfPresent(payOrder.getUserCardId(), payOrder.getUserId());
		PayRequest req = PayRequest.builder()
				.payNo(payOrder.getPayNo())
				.bizOrderNo(payOrder.getBizOrderNo())
				.userId(cmd.getUserId())
				.amount(payOrder.getThisAmount())
				.channelCode(payOrder.getChannelCode())
				.payMode(payOrder.getPayMode())
				.channelTraceNo(payOrder.getChannelTraceNo())
				.notifyUrl(payOrder.getNotifyUrl())
				.authCode(authCard != null ? authCard.getAuthCodeEnc() : null)
				.payOrderSnapshot(buildPayOrderSnapshot(payOrder, null))
				.bindCardSnapshot(buildBindCardSnapshot(authCard))
				.logId(logId)
				.config(ac.getConfig())
				.extra(cmd.getExtra())
				.build();
		ChannelResult channelResult = execute(logId, () -> ac.getAdapter().queryPay(req));

		// 本地查询执行异常（通道 SDK 抛错或返回 null）时，保持当前订单状态，不推进状态机
		// 这类错误是临时性的，不应将 PROCESSING 订单误判为失败
		if (isLocalQueryExecutionFailure(channelResult)) {
			log.warn("[platform] [PaymentService] 主动查询支付结果执行异常，保持原支付状态: payNo={}, failCode={}, failMsg={}",
					payOrder.getPayNo(), channelResult.getFailCode(), channelResult.getFailMsg());
			// 返回当前 PROCESSING 状态，前端可稍后重试查询
			return enrichPaySceneParams(PayResult.from(payOrder.getPayNo(),
					ChannelResult.pending(payOrder.getChannelCode(),payOrder.getPayNo(), payOrder.getChannelTraceNo(), channelResult.getRawResponse()),
					Objects.equals(Boolean.TRUE, payOrder.getForceDeduct())), payOrder, channelResult);
		}
		// 推进状态机并执行副作用
		PlatformProcessResult platformProcessResult = platformResultProcessor.processPayResult(payOrder.getPayNo(), channelResult);
		platformResultSideEffectService.apply(platformProcessResult, channelResult);
		// 查询结果为失败时清除幂等标记，允许业务重新发起支付
		if (channelResult.getStatus() == ChannelResult.Status.FAILED && !isBlank(payOrder.getBizBillNo())) {
			idempotentService.clear(buildPayIdempotentKey(payOrder.getBizPayNo(), payOrder.getBizBillNo()));
		}
		log.info("[platform] [PaymentService] 主动查询支付结果: payNo={}, status={}", payOrder.getPayNo(), channelResult.getStatus());
		// 补齐微信/支付宝跳转场景的 redirectUrl / jsApiParams
		return enrichPaySceneParams(PayResult.from(payOrder.getPayNo(), channelResult, Objects.equals(Boolean.TRUE, payOrder.getForceDeduct())),
				payOrder, channelResult);
	}

	/**
	 * 扫描并关闭超时的支付单（由调度器调用）。
	 *
	 * <p>每次从数据库捞取最多 {@code limit} 条到期未终态的支付单，逐条尝试关单。
	 * 同时在应用启动时触发一次（{@code ApplicationReadyEvent}），防止重启后遗留超时单。
	 *
	 * @param limit 单批次最大处理量，0 或负数时默认取 100
	 * @return 本次实际关闭的支付单数量
	 */
	@Transactional
	public int closeExpiredPays(int limit) {
		// limit <= 0 时使用默认批次大小，防止无限扫描
		int batchSize = limit <= 0 ? 100 : limit;
		LocalDateTime now = LocalDateTime.now();
		// 查询 expiredAt <= now 且仍处于活跃状态（INIT/PROCESSING）的支付单
		List<PlatformPayOrderDO> expiredPays = platformPayOrderMapper.selectExpiredActivePays(
				now,
				now.minus(PAY_TTL),
				batchSize);
		if (ObjectUtils.isEmpty(expiredPays)) {
			return 0;
		}
		int closedCount = 0;
		for (PlatformPayOrderDO payOrder : expiredPays) {
			// expirePayIfNecessary 内部会再次校验，避免并发时重复关单
			if (expirePayIfNecessary(payOrder)) {
				closedCount++;
			}
		}
		return closedCount;
	}

	// ─── Private helpers ──────────────────────────────────────────────────

	/**
	 * 路由支付请求，根据入参决定走指定通道、billType 路由或强制扣款。
	 */
	private PlatformPaymentRouter.RouteDecision routePayRequest(InitiatePayCmd cmd) {
		PlatformPaymentRouter.PayContext ctx = new PlatformPaymentRouter.PayContext(
				cmd.isWechatEnv(), cmd.isAlipayEnv(), cmd.isQuickPayEnabled(), cmd.getPayMode());
		String bizBillNo = cmd.getBizBillNo();

		if (cmd.isForceDeduct()) {
			return router.forceRoute(cmd.getBillType(), bizBillNo, cmd.getChannelCode(), ctx);
		} else if (!isBlank(cmd.getChannelCode()) && !isBlank(cmd.getBillType()) && !isBlank(bizBillNo)) {
			return router.routeSpecifiedChannel(cmd.getBillType(), bizBillNo, cmd.getChannelCode(), ctx);
		} else if (!isBlank(cmd.getChannelCode())) {
			return router.route(cmd.getChannelCode(), ctx);
		} else if (!isBlank(cmd.getBillType())) {
			return router.routeByBillType(cmd.getBillType(), bizBillNo, ctx);
		}
		throw new IllegalStateException("支付路由参数缺失");
	}

	/**
	 * 加载用户指定的有效绑卡（必须存在且处于 ACTIVE 状态）。
	 *
	 * @param userCardId 绑卡 ID，为 null 时直接返回 null（非绑卡支付场景）
	 * @param userId     用户 ID，用于归属校验
	 * @return 绑卡实体，或 null
	 */
	private PlatformBindCardDO loadActiveAuthCard(Long userCardId, Long userId) {
		if (userCardId == null) return null;
		PlatformBindCardDO card = userCardMapper.selectByIdAndUserId(userCardId, userId)
				.orElseThrow(() -> new PaymentException("CARD_NOT_FOUND", "用户银行卡不存在或不属于该用户"));
		if (card.getStatus() != CardStatus.ACTIVE) {
			throw new PaymentException("CARD_DISABLED", "用户银行卡已禁用");
		}
		return card;
	}

	/**
	 * 加载有效绑卡，userId 或 userCardId 为 null 时直接返回 null。
	 */
	private PlatformBindCardDO loadActiveAuthCardIfPresent(Long userCardId, Long userId) {
		if (userCardId == null || userId == null) {
			return null;
		}
		return loadActiveAuthCard(userCardId, userId);
	}

	/**
	 * 确保账单会话存在；若已被取消则重新激活为 PARTIAL 状态。
	 * bizBillNo 为空时跳过（纯支付单模式，不依赖账单会话）。
	 */
	private void ensureBillSession(InitiatePayCmd cmd) {
		String bizBillNo = cmd.getBizBillNo();
		if (isBlank(bizBillNo)) return;
		if (!sessionMapper.existsByBizBillNo(bizBillNo)) {
			PlatformBillPaymentSessionDO session = new PlatformBillPaymentSessionDO();
			session.setBizBillNo(bizBillNo);
			session.setUserId(cmd.getUserId());
			session.setTotalAmount(cmd.getTotalBillAmount() != null ? cmd.getTotalBillAmount() : cmd.getAmount());
			session.setPaidAmount(0L);
			session.setStatus(BillPaymentSessionStatus.PARTIAL);
			sessionMapper.insert(session);
			return;
		}
		sessionMapper.selectByBizBillNo(bizBillNo)
				.filter(session -> session.getStatus() == BillPaymentSessionStatus.CANCELLED)
				.ifPresent(session -> sessionMapper.updateStatus(bizBillNo, BillPaymentSessionStatus.PARTIAL));
	}

	/**
	 * 根据命令和路由决策构建支付流水 DO，状态初始为 INIT。
	 */
	private PlatformPayOrderDO buildPayOrder(String payNo, InitiatePayCmd cmd,
											 PlatformPaymentRouter.RouteDecision decision, String notifyUrl) {
		PlatformPayOrderDO r = new PlatformPayOrderDO();
		r.setPayNo(payNo);
		r.setBizPayNo(cmd.getBizPayNo());
		r.setBizBillNo(cmd.getBizBillNo());
		r.setBizOrderNo(cmd.getBizOrderNo());
		r.setThisAmount(cmd.getAmount());
		r.setChannelCode(decision.getChannelCode());
		r.setPayMode(decision.getPayMode());
		r.setPaySource(cmd.getPaySource());
		r.setUserCardId(cmd.getUserCardId());
		r.setUserId(cmd.getUserId());
		r.setOperatorUserId(cmd.getOperatorUserId());
		r.setRemark(cmd.getRemark());
		r.setStatus(ChannelResult.Status.INIT);
		r.setAction(PayNextAction.NONE);
		r.setForceDeduct(decision.isForceDeduct());
		r.setNotifyUrl(notifyUrl);
		r.setExpiredAt(nextExpiredAt());
		return r;
	}

	/**
	 * 取消同一账单下已超时的短信未确认支付单，防止旧挂单阻塞新支付。
	 */
	private void cancelExpiredSmsPays(String bizBillNo) {
		if (isBlank(bizBillNo)) {
			return;
		}
		List<PlatformPayOrderDO> activePays = platformPayOrderMapper.selectActiveByBizBillNo(bizBillNo);
		if (ObjectUtils.isEmpty(activePays)) {
			return;
		}
		for (PlatformPayOrderDO payOrder : activePays) {
			if (payOrder == null) {
				continue;
			}
			expirePayIfNecessary(payOrder);
		}
	}

	/**
	 * 若支付单已超时则关单，返回 true 表示本次执行了关单操作。
	 * 非活跃状态或未超时时直接返回 false，不做任何操作。
	 */
	@Transactional
	public boolean expirePayIfNecessary(PlatformPayOrderDO payOrder) {
		if (payOrder == null) {
			return false;
		}
		if (!isActivePay(payOrder.getStatus())) {
			return false;
		}
		if (!isExpired(payOrder.getExpiredAt())) {
			return false;
		}
		closePayByBusiness(payOrder, CANCEL_FAIL_CODE_EXPIRED, CANCEL_FAIL_MSG_EXPIRED);
		return true;
	}

	/**
	 * 本地关单（业务主动关闭或超时），更新状态为 FAILED，并清理账单会话与幂等标记。
	 * 通过乐观更新（updateToFailed）保证并发安全：只有更新成功才执行副作用。
	 */
	private ChannelResult closePayByBusiness(PlatformPayOrderDO payOrder, String failCode, String failMsg) {
		// 乐观更新：仅当支付单仍处于活跃状态时才能关单，并发时只有一次更新成功
		int updated = platformPayOrderMapper.updateToFailed(payOrder.getPayNo(), payOrder.getChannelTraceNo(),
				failCode, failMsg, payOrder.getRedirectUrl(), payOrder.getSceneParams());
		if (updated > 0) {
			ChannelResult channelResult = ChannelResult.failed(payOrder.getChannelCode(), payOrder.getPayNo(), payOrder.getChannelTraceNo(), failCode, failMsg, null);
			if (!isBlank(payOrder.getBizBillNo())) {
				// 释放幂等标记，允许业务重新发起新支付
				idempotentService.clear(buildPayIdempotentKey(payOrder.getBizPayNo(), payOrder.getBizBillNo()));
				// 同步关闭账单会话（如已支付完成则跳过）
				closeBillSession(payOrder.getBizBillNo());
			}
			// 执行副作用（不注册补偿、不累计金额），仅触发通知
			platformResultSideEffectService.apply(buildBusinessCloseProcessResult(payOrder), channelResult);
			log.info("[platform] [PaymentService] 取消未完成支付: payNo={}, bizBillNo={}, failCode={}",
					payOrder.getPayNo(), payOrder.getBizBillNo(), failCode);
			return channelResult;
		}
		// updated == 0：状态已被其他并发操作推进，本次关单未生效
		return ChannelResult.failed(payOrder.getChannelCode(), payOrder.getPayNo(), payOrder.getChannelTraceNo(), "PAY_NOT_CANCELLED", "支付单状态已变化，取消未生效", null);
	}

	/**
	 * 构造业务主动关单时的处理结果（不触发补偿注册、金额累计为 0）。
	 */
	private PlatformProcessResult buildBusinessCloseProcessResult(PlatformPayOrderDO payOrder) {
		return PlatformProcessResult.builder()
				.stateChanged(true)
				.registerCompensation(false)
				.advanceBindGroup(false)
				.bizNo(payOrder.getPayNo())
				.opType(OpType.PAY)
				.bizBillNo(payOrder.getBizBillNo())
				.amountDelta(0L)
				.build();
	}

	/**
	 * 关闭账单支付会话（已 PAID 的会话不做操作）。
	 */
	private void closeBillSession(String bizBillNo) {
		if (isBlank(bizBillNo)) {
			return;
		}
		sessionMapper.selectByBizBillNo(bizBillNo).ifPresent(session -> {
			if (session.getStatus() == BillPaymentSessionStatus.PAID) {
				log.info("[platform] [PaymentService] 账单会话已支付完成，跳过取消关闭: bizBillNo={}", bizBillNo);
				return;
			}
			sessionMapper.updateStatus(bizBillNo, BillPaymentSessionStatus.CANCELLED);
			log.info("[platform] [PaymentService] 账单支付会话已关闭: bizBillNo={}, status={}",
					bizBillNo, BillPaymentSessionStatus.CANCELLED);
		});
	}

	private boolean isExpired(LocalDateTime expiredAt) {
		if (expiredAt == null) {
			return false;
		}
		return !expiredAt.isAfter(LocalDateTime.now());
	}

	/**
	 * 判断支付单是否处于可操作的活跃状态（INIT 或 PROCESSING）。
	 */
	private boolean isActivePay(ChannelResult.Status status) {
		return Objects.equals(ChannelResult.Status.INIT, status)
				|| Objects.equals(ChannelResult.Status.PROCESSING, status);
	}

	private void ensurePayReadable(PlatformPayOrderDO payOrder, Long userId) {
		ensurePayOwnerMatched(payOrder, userId, "支付单不属于当前用户，禁止查询");
	}

	/**
	 * 判断是否为本地查询执行失败（SDK 抛错或返回 null），而非通道真实返回的失败结果。
	 * 这类异常不应推进状态机，避免误将临时网络错误识别为支付失败。
	 */
	private boolean isLocalQueryExecutionFailure(ChannelResult result) {
		if (result == null || result.getStatus() != ChannelResult.Status.FAILED) {
			return false;
		}
		return Objects.equals("UNKNOWN", result.getChannelCode())
				&& (Objects.equals("EXECUTE_ERROR", result.getFailCode())
				|| Objects.equals("NULL_RESULT", result.getFailCode()));
	}

	/**
	 * 补齐支付场景特有的返回字段（redirectUrl / jsApiParams）。
	 * 按优先级从 channelResult → payOrder 字段 → 历史发起日志 中逐级回填，
	 * 适用于微信/支付宝收银台跳转场景下前端主动查询时的参数恢复。
	 */
	private PayResult enrichPaySceneParams(PayResult result, PlatformPayOrderDO payOrder, ChannelResult channelResult) {
		// 非 PROCESSING 状态或非跳转场景时无需补齐，直接返回
		if (result == null || payOrder == null || !needReturnPaySceneParams(result, payOrder)) {
			return result;
		}
		// 优先级 1：从当次 channelResult 中获取最新跳转参数
		if (isBlank(result.getRedirectUrl()) && channelResult != null && !isBlank(channelResult.getRedirectUrl())) {
			result.setRedirectUrl(channelResult.getRedirectUrl());
		}
		if (isBlank(result.getJsApiParams()) && channelResult != null && !isBlank(channelResult.getJsApiParams())) {
			result.setJsApiParams(channelResult.getJsApiParams());
		}
		// 已有完整参数时直接返回
		if (!isBlank(result.getRedirectUrl()) || !isBlank(result.getJsApiParams())) {
			return result;
		}
		// 优先级 2：从支付订单字段读取历史发起时保存的跳转地址
		if (isBlank(result.getRedirectUrl()) && !isBlank(payOrder.getRedirectUrl())) {
			result.setRedirectUrl(payOrder.getRedirectUrl());
		}
		if (isBlank(result.getJsApiParams()) && !isBlank(payOrder.getSceneParams())) {
			result.setJsApiParams(payOrder.getSceneParams());
		}
		if (!isBlank(result.getRedirectUrl()) || !isBlank(result.getJsApiParams())) {
			return result;
		}
		// 优先级 3：解析当次 channelResult 的原始响应 JSON
		PayMode payMode = payOrder.getPayMode();
		PaySceneParams queryParams = channelResult == null ? null : extractPaySceneParams(toJsonString(channelResult.getRawResponse()), payMode);
		if (queryParams != null) {
			result.setRedirectUrl(queryParams.getRedirectUrl());
			result.setJsApiParams(queryParams.getJsApiParams());
		}
		if (!isBlank(result.getRedirectUrl()) || !isBlank(result.getJsApiParams())) {
			return result;
		}
		// 优先级 4：从历史 PAY_INIT 操作日志中恢复跳转参数（适用于发起时已返回但当前查询未返回的情况）
		PaySceneParams params = loadPaySceneParamsFromInitLog(payOrder);
		if (params == null) {
			return result;
		}
		if (isBlank(result.getRedirectUrl())) {
			result.setRedirectUrl(params.getRedirectUrl());
		}
		if (isBlank(result.getJsApiParams())) {
			result.setJsApiParams(params.getJsApiParams());
		}
		return result;
	}

	private String toJsonString(Object value) {
		if (value == null) {
			return null;
		}
		if (value instanceof String) {
			return (String) value;
		}
		return JSON.toJSONString(value);
	}

	/**
	 * 判断是否需要回填支付场景参数（仅 PROCESSING 状态下的微信/支付宝跳转场景需要）。
	 */
	private boolean needReturnPaySceneParams(PayResult result, PlatformPayOrderDO payOrder) {
		if (result.getStatus() != ChannelResult.Status.PROCESSING) {
			return false;
		}
		PayMode payMode = payOrder.getPayMode();
		return payMode == PayMode.ALIPAY_REDIRECT || payMode == PayMode.WECHAT_PAY;
	}

	/**
	 * 从最近一条 PAY_INIT 操作日志中解析跳转参数（适用于查询时当前 channelResult 无参数的情况）。
	 */
	private PaySceneParams loadPaySceneParamsFromInitLog(PlatformPayOrderDO payOrder) {
		List<PlatformOpLogDO> logs = platformOpLogMapper.selectByBizNo(payOrder.getPayNo());
		if (ObjectUtils.isEmpty(logs)) {
			return null;
		}
		for (int i = logs.size() - 1; i >= 0; i--) {
			PlatformOpLogDO opLog = logs.get(i);
			if (opLog == null || opLog.getOpType() != OpLogType.PAY_INIT) {
				continue;
			}
			PaySceneParams params = extractPaySceneParams(opLog.getChannelResponse(), payOrder.getPayMode());
			if (params != null && (!isBlank(params.getRedirectUrl()) || !isBlank(params.getJsApiParams()))) {
				return params;
			}
		}
		return null;
	}

	/**
	 * 从通道响应 JSON 中解析跳转 URL 或 jsApiParams。
	 * 支持多种字段命名惯例（redirectUrl / url / payUrl / cashierUrl 等），
	 * 支付宝场景下直接将纯字符串响应视为跳转 URL。
	 */
	private PaySceneParams extractPaySceneParams(String channelResponse, PayMode payMode) {
		if (isBlank(channelResponse)) {
			return null;
		}
		try {
			Object parsed = JSON.parse(channelResponse);
			if (parsed instanceof String) {
				String value = ((String) parsed).trim();
				// 支付宝场景下纯字符串响应即为跳转 URL
				if (payMode == PayMode.ALIPAY_REDIRECT && !isBlank(value)) {
					return PaySceneParams.builder().redirectUrl(value).build();
				}
				return null;
			}
			if (parsed instanceof JSONObject) {
				JSONObject json = (JSONObject) parsed;
				// 兼容多种通道字段命名惯例，递归搜索 JSON 树
				return PaySceneParams.builder()
						.redirectUrl(findStringValue(json, 0, "redirectUrl", "redirect_url", "url", "payUrl", "pay_url", "cashierUrl", "cashier_url"))
						.jsApiParams(findJsonValue(json, 0, "jsApiParams", "js_api_params", "jsApi", "jsapi", "payParams", "pay_params"))
						.build();
			}
		} catch (Exception e) {
			// 解析异常时支付宝场景降级：将原始字符串作为跳转 URL 使用
			if (payMode == PayMode.ALIPAY_REDIRECT) {
				return PaySceneParams.builder().redirectUrl(channelResponse).build();
			}
			log.warn("[platform] [PaymentService] 解析发起支付操作日志失败: payMode={}, msg={}", payMode, e.getMessage());
		}
		return null;
	}

	private String findStringValue(JSONObject json, int depth, String... keys) {
		String value = findJsonValue(json, depth, keys);
		return isBlank(value) ? null : value;
	}

	/**
	 * 在 JSON 对象/数组中递归查找指定 key 对应的字符串值，最多递归 3 层。
	 */
	private String findJsonValue(Object node, int depth, String... keys) {
		// 防止无限递归：最多向下探 3 层
		if (node == null || depth > 3) {
			return null;
		}
		if (node instanceof JSONObject) {
			JSONObject json = (JSONObject) node;
			// 先在当前层按 key 列表顺序查找
			for (String key : keys) {
				Object value = json.get(key);
				if (value instanceof String && !isBlank((String) value)) {
					return (String) value;
				}
				// 非 JSON 嵌套的非空标量值，序列化为字符串返回
				if (value != null && !(value instanceof JSONObject) && !(value instanceof JSONArray)) {
					return JSON.toJSONString(value);
				}
			}
			// 当前层未找到，递归搜索所有子节点
			for (Object value : json.values()) {
				String found = findJsonValue(value, depth + 1, keys);
				if (!isBlank(found)) {
					return found;
				}
			}
			return null;
		}
		if (node instanceof JSONArray) {
			// 数组场景：遍历数组元素继续递归
			for (Object value : (JSONArray) node) {
				String found = findJsonValue(value, depth + 1, keys);
				if (!isBlank(found)) {
					return found;
				}
			}
		}
		return null;
	}


	/**
	 * 校验支付单是否可取消：归属用户一致，且状态为 INIT 或 PROCESSING。
	 */
	private void ensurePayCancelable(PlatformPayOrderDO payOrder, Long userId) {
		ensurePayOwnerMatched(payOrder, userId, "支付单不属于当前用户，禁止取消");
		if (Objects.equals(ChannelResult.Status.SUCCESS, payOrder.getStatus())) {
			throw new PaymentException("PAY_ALREADY_PAID", "支付单已支付成功，不能取消");
		}
		if (Objects.equals(ChannelResult.Status.FAILED, payOrder.getStatus())) {
			throw new PaymentException("PAY_ALREADY_CLOSED", "支付单已关闭，无需重复取消");
		}
		if (!isActivePay(payOrder.getStatus())) {
			throw new PaymentException("INVALID_STATE", "当前支付状态不允许取消: " + payOrder.getStatus());
		}
	}

	/**
	 * 校验支付单归属用户，不一致时抛出业务异常。
	 */
	private void ensurePayOwnerMatched(PlatformPayOrderDO payOrder, Long userId, String message) {
		if (payOrder.getUserId() == null || !Objects.equals(userId, payOrder.getUserId())) {
			throw new PaymentException("PAY_OWNER_MISMATCH", message);
		}
	}

	private String defaultCancelReason(String reason) {
		return isBlank(reason) ? "业务取消支付" : reason.trim();
	}

	/** 检查通道是否声明支持主动取消能力 */
	private boolean supportsChannelCancel(String channelCode) {
		return channelRegistry.get(channelCode).capability().isSupportCancel();
	}

	/** 计算支付单过期时间 = 当前时间 + PAY_TTL */
	private LocalDateTime nextExpiredAt() {
		return LocalDateTime.now().plus(PAY_TTL);
	}
}