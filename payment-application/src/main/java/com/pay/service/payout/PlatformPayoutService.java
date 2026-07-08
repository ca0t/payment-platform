package com.pay.service.payout;

import com.pay.util.RequestIpUtil;
import com.pay.channel.ChannelResult;
import com.pay.channel.PayoutRequest;
import com.pay.adapter.ChannelRegistry;
import com.pay.domain.entity.*;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.status.CardStatus;
import com.pay.domain.enums.type.OpLogType;
import com.pay.exception.PaymentException;
import com.pay.idempotent.PlatformIdempotentService;
import com.pay.mapper.PlatformBindGroupMapper;
import com.pay.mapper.PlatformPayoutConfigMapper;
import com.pay.mapper.PlatformPayoutOrderMapper;
import com.pay.mapper.PlatformBindCardMapper;
import com.pay.oplog.PlatformOpLogService;
import com.pay.service.support.PlatformBaseService;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.result.PlatformResultProcessor;
import com.pay.service.result.PlatformResultSideEffectService;
import com.pay.service.payout.command.InitiatePayoutCmd;
import com.pay.service.payout.command.QueryPayoutCmd;
import com.pay.service.payout.result.PayoutResult;
import com.pay.util.PlatformOrderNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.pay.idempotent.IdempotentKeyGenerator.buildPayoutIdempotentKey;

/**
 * 代付应用服务。
 *
 * <p>职责：
 * <ul>
 *   <li>校验代付请求与失败重试约束。</li>
 *   <li>解析可用绑卡信息并构造代付订单。</li>
 *   <li>调用通道发起代付或主动查询代付结果。</li>
 *   <li>驱动结果状态机并处理幂等释放。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformPayoutService extends PlatformBaseService {

	private final ChannelRegistry                       channelRegistry;
	private final PlatformOpLogService                  platformOpLogService;
	private final PlatformResultProcessor platformResultProcessor;
	private final PlatformOrderNoGenerator              orderNoGen;
	private final PlatformResultSideEffectService platformResultSideEffectService;
	private final PlatformPayoutOrderMapper             platformPayoutOrderMapper;
	private final PlatformPayoutConfigMapper            platformPayoutConfigMapper;
	private final PlatformIdempotentService             idempotentService;
	private final PlatformBindGroupMapper platformBindGroupMapper;
	private final PlatformBindCardMapper platformBindCardMapper;

	/** 全局代付通道配置键。 */
	private static final String GLOBAL_PAYOUT_KEY = "GLOBAL_PAYOUT";

	/**
	 * 发起代付。
	 *
	 * @param cmd 代付命令
	 * @return 代付结果
	 */
	@Transactional
	public PayoutResult initiatePayout(InitiatePayoutCmd cmd) {
		// Step 1：校验必填参数，拒绝非法请求
		validateInitiateCmd(cmd);
		PlatformPayoutOrderDO latestPayout = platformPayoutOrderMapper.selectByBizOrderNo(cmd.getBizOrderNo()).orElse(null);
		// 历史失败单：允许重试；历史成功/进行中：拒绝重复发起
		validateRetryable(latestPayout, cmd);

		// Step 2：确定代付通道（命令中指定优先，否则使用全局默认配置）
		String channelCode = cmd.getChannelCode();
		if (StringUtils.isBlank(channelCode)) {
			channelCode = platformPayoutConfigMapper.selectByKey(GLOBAL_PAYOUT_KEY)
					.map(PlatformPayoutConfigDO::getChannelCode)
					.orElseThrow(() -> new PaymentException("PAYOUT_CONFIG_MISSING",
							"Global payout channel not configured"));
		}

		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(channelCode);
		// Step 3：校验通道声明支持代付能力
		if (!ac.capability().isSupportPayout()) {
			throw new PaymentException("PAYOUT_NOT_SUPPORTED", "Channel does not support payout: " + channelCode);
		}

		// 解析收款方绑卡记录，获取银行账号明文
		PlatformBindCardDO bindCard = resolvePayoutCard(cmd);
		PlatformBindGroupDO bindGroup = platformBindGroupMapper.selectByGroupNo(bindCard.getBindGroupNo())
				.orElseThrow(() -> new PaymentException("BIND_GROUP_NOT_FOUND", "绑卡组不存在: " + bindCard.getBindGroupNo()));
		String bankCardNo = decryptNullable(bindGroup.getBankCardNoEnc());
		if (StringUtils.isBlank(bankCardNo)) {
			throw new PaymentException("BANK_CARD_NOT_FOUND", "绑卡批次缺少可用银行卡号");
		}
		if (StringUtils.isBlank(bindCard.getBankName()) || StringUtils.isBlank(bindCard.getUserName())) {
			throw new PaymentException("CARD_INFO_INCOMPLETE", "绑卡记录缺少银行名称或持卡人信息");
		}
		// 幂等抢占：防止并发或重试重复发起代付
		String idempotentKey = buildPayoutIdempotentKey(cmd.getBizOrderNo());
		if (!idempotentService.tryMark(idempotentKey, cmd.getBizOrderNo())) {
			log.info("[platform] [PayoutService] 拦截重复代付请求: bizOrderNo={}", cmd.getBizOrderNo());
			return PayoutResult.fromStored(
					null,
					cmd.getBizOrderNo(),
					cmd.getChannelCode(),
					null,
					ChannelResult.Status.FAILED
			);
		}

		// Step 4：创建代付订单；失败重试时新增一条尝试记录，保留历史失败流水
		String payoutNo = orderNoGen.generatePayoutNo();
		// attemptNo 从历史失败单累加，用于区分同一业务单号的多次尝试
		int attemptNo = latestPayout == null || latestPayout.getAttemptNo() == null ? 1 : latestPayout.getAttemptNo() + 1;
		long logId = platformOpLogService.logBizRequest(payoutNo, OpLogType.PAYOUT_INIT, OpLogSourceMode.ADMIN, channelCode, cmd,
				cmd.getOperatorUserId() == null ? null : cmd.getOperatorUserId());

		PlatformPayoutOrderDO payout = new PlatformPayoutOrderDO();
		payout.setPayoutNo(payoutNo);
		payout.setBizOrderNo(cmd.getBizOrderNo());
		payout.setAttemptNo(attemptNo);
		payout.setUserId(cmd.getUserId());
		payout.setBankCardId(bindCard.getId());
		payout.setBankCardNoEnc(bindGroup.getBankCardNoEnc());
		payout.setAmount(cmd.getAmount());
		payout.setChannelCode(channelCode);
		payout.setStatus(ChannelResult.Status.INIT);
		try {
			platformPayoutOrderMapper.insert(payout);
		} catch (DuplicateKeyException e) {
			throw new PaymentException("PAYOUT_RETRY_CONFLICT", "代付单状态已变化，无法重复发起: " + cmd.getBizOrderNo(), e);
		}

		String notifyUrl = StringUtils.defaultIfBlank(
				cmd.getNotifyUrl(),
				ac.getConfig().getPayoutCallbackUrl() + ac.getConfig().getChannelCode()
		);

		// 5. 调用 Adapter
		PayoutRequest req = PayoutRequest.builder()
				.payoutNo(payoutNo)
				.bizOrderNo(cmd.getBizOrderNo())
				.userId(cmd.getUserId())
				.idCardNo(cmd.getIdCardNo())
				.amount(cmd.getAmount())
				.channelCode(channelCode)
				.payoutOrderSnapshot(buildPayoutOrderSnapshot(payout))
				.bindCardSnapshot(buildBindCardSnapshot(bindCard))
				.bankCardNo(bankCardNo)
				.bankName(bindCard.getBankName())
				.accountName(bindCard.getUserName())
				.mobile(bindCard.getMobile())
				.clientIp(RequestIpUtil.resolveClientIp(cmd.getClientIp()))
				.config(ac.getConfig())
				.notifyUrl(notifyUrl)
				.extra(cmd.getExtra())
				.logId(logId)
				.build();

		ChannelResult result = execute(logId, () -> ac.getAdapter().initiatePayout(req));

		PlatformProcessResult platformProcessResult = platformResultProcessor.processPayoutResult(payoutNo, result);
		platformResultSideEffectService.apply(platformProcessResult, result);
		if (result.getStatus() == ChannelResult.Status.FAILED) {
			idempotentService.clear(idempotentKey);
			log.info("[platform] [PaymentService] 代付失败，已清除幂等标记以允许重试: bizBillNo={}", cmd.getBizOrderNo());
		}

		log.info("[platform] [PayoutService] 发起代付: payoutNo={}, channel={}, status={}",
				payoutNo, channelCode, result.getStatus());

		return PayoutResult.from(payoutNo, cmd.getBizOrderNo(), channelCode, result);
	}

	/**
	 * 主动查询代付结果。
	 *
	 * @param cmd 代付查询命令
	 * @return 代付结果
	 */
	@Transactional
	public PayoutResult queryPayout(QueryPayoutCmd cmd) {
		PlatformPayoutOrderDO payoutOrder = platformPayoutOrderMapper.selectByPayoutNo(cmd.getPayoutNo())
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "代付订单不存在: " + cmd.getPayoutNo()));
		validatePayoutReadable(payoutOrder, cmd.getUserId());

		long logId = saveLog(cmd.getPayoutNo(), OpLogType.PAYOUT_QUERY, payoutOrder.getChannelCode(), cmd, cmd.getOperatorUserId());
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(payoutOrder.getChannelCode());
		PlatformBindCardDO bindCard = payoutOrder.getBankCardId() == null ? null : platformBindCardMapper.selectById(payoutOrder.getBankCardId());
		PayoutRequest req = PayoutRequest.builder()
				.payoutNo(payoutOrder.getPayoutNo())
				.bizOrderNo(payoutOrder.getBizOrderNo())
				.userId(payoutOrder.getUserId())
				.amount(payoutOrder.getAmount())
				.channelCode(payoutOrder.getChannelCode())
				.payoutOrderSnapshot(buildPayoutOrderSnapshot(payoutOrder))
				.bindCardSnapshot(buildBindCardSnapshot(bindCard))
				.channelTraceNo(payoutOrder.getChannelTraceNo())
				.clientIp(RequestIpUtil.resolveClientIp(cmd.getClientIp()))
				.logId(logId)
				.config(ac.getConfig())
				.extra(cmd.getExtra())
				.build();

		ChannelResult result = execute(logId, () -> ac.getAdapter().queryPayout(req));
		PlatformProcessResult platformProcessResult = platformResultProcessor.processPayoutResult(payoutOrder.getPayoutNo(), result);
		platformResultSideEffectService.apply(platformProcessResult, result);
		if (result.getStatus() == ChannelResult.Status.FAILED && StringUtils.isNotBlank(payoutOrder.getBizOrderNo())) {
			idempotentService.clear(buildPayoutIdempotentKey(payoutOrder.getBizOrderNo()));
		}

		log.info("[platform] [PayoutService] 主动查询代付结果: payoutNo={}, status={}",
				payoutOrder.getPayoutNo(), result.getStatus());
		return PayoutResult.from(payoutOrder.getPayoutNo(), payoutOrder.getBizOrderNo(), payoutOrder.getChannelCode(), result);
	}


	// ─── Private helpers ──────────────────────────────────────────────────
	/**
	 * 校验失败重试时，关键维度仍与历史失败单一致。
	 *
	 * @param latestPayout 历史最新代付单
	 * @param cmd 当前代付命令
	 */
	private void validateRetryable(PlatformPayoutOrderDO latestPayout, InitiatePayoutCmd cmd) {
		if (latestPayout == null) {
			return;
		}
		if (!Objects.equals(ChannelResult.Status.FAILED, latestPayout.getStatus())) {
			throw new PaymentException("DUPLICATE_PAYOUT", "代付已存在: " + cmd.getBizOrderNo());
		}
		if (!Objects.equals(cmd.getUserId(), latestPayout.getUserId())) {
			throw new PaymentException("PAYOUT_RETRY_MISMATCH", "重复发起代付的用户不一致: " + cmd.getBizOrderNo());
		}
		if (!Objects.equals(cmd.getAmount(), latestPayout.getAmount())) {
			throw new PaymentException("PAYOUT_RETRY_MISMATCH", "重复发起代付的金额不一致: " + cmd.getBizOrderNo());
		}
	}

	/**
	 * 校验代付发起命令的必填参数。
	 *
	 * @param cmd 代付命令
	 */
	private void validateInitiateCmd(InitiatePayoutCmd cmd) {
		if (StringUtils.isBlank(cmd.getBizOrderNo())) {
			throw new PaymentException("MISSING_BIZ_ORDER_NO", "bizOrderNo 不能为空");
		}
		if (cmd.getUserId() == null) {
			throw new PaymentException("MISSING_USER_ID", "userId 不能为空");
		}
		if (cmd.getAmount() == null || cmd.getAmount() <= 0) {
			throw new PaymentException("PAYOUT_AMOUNT_ERROR", "代付金额必须大于 0");
		}
	}

	/**
	 * 解析本次代付使用的绑卡记录。
	 *
	 * @param cmd 代付命令
	 * @return 可用绑卡记录
	 */
	private PlatformBindCardDO resolvePayoutCard(InitiatePayoutCmd cmd) {
		if (cmd.getBankCardId() != null) {
			PlatformBindCardDO card = platformBindCardMapper.selectByIdAndUserId(cmd.getBankCardId(), cmd.getUserId())
					.orElseThrow(() -> new PaymentException("CARD_NOT_FOUND", "绑卡记录不存在或不属于当前用户"));
			if (!Objects.equals(CardStatus.ACTIVE, card.getStatus())) {
				throw new PaymentException("CARD_NOT_ACTIVE", "当前卡不可用");
			}
			return card;
		}
		throw new PaymentException("CARD_NOT_FOUND", "当前用户没有可用的已绑卡记录");
	}

	/**
	 * 解密可选的密文字段。
	 *
	 * @param ciphertext 密文
	 * @return 明文；空值时返回 {@code null}
	 */
	private String decryptNullable(String ciphertext) {
		return StringUtils.isBlank(ciphertext) ? null : ciphertext;
	}

	/**
	 * 校验代付订单是否允许当前用户读取。
	 *
	 * @param payoutOrder 代付订单
	 * @param userId 当前用户
	 */
	private void validatePayoutReadable(PlatformPayoutOrderDO payoutOrder, Long userId) {
		if (userId != null && !Objects.equals(userId, payoutOrder.getUserId())) {
			throw new PaymentException("ORDER_NOT_FOUND", "代付订单不存在: " + payoutOrder.getPayoutNo());
		}
	}



}
