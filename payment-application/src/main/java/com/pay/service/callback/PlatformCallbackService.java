package com.pay.service.callback;

import com.pay.adapter.PaymentChannelAdapter;
import com.pay.channel.ChannelResult;
import com.pay.adapter.ChannelRegistry;
import com.pay.config.PlatformChannelConfig;
import com.pay.domain.entity.*;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import com.pay.domain.enums.type.OpType;
import com.pay.exception.ChannelNotFoundException;
import com.pay.mapper.*;
import com.pay.service.inbox.PlatformResultInboxConsumer;
import com.pay.service.inbox.PlatformResultInboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.net.InetAddress;
import java.util.Optional;

/**
 * 通道回调处理服务。
 *
 * <p>处理链路：
 * <ul>
 *   <li>先记录原始回调报文，确保审计链路完整。</li>
 *   <li>通过适配器验签并解析为统一的 {@link ChannelResult}。</li>
 *   <li>解析业务归属后，将结果写入结果入箱。</li>
 *   <li>事务提交后触发即时消费，由入箱消费器推进状态机。</li>
 *   <li>最终返回通道要求的 ACK 报文。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformCallbackService {

	private final ChannelRegistry                       channelRegistry;
	private final PlatformResultInboxService platformResultInboxService;
	private final PlatformResultInboxConsumer platformResultInboxConsumer;
	private final PlatformPayoutOrderMapper             platformPayoutOrderMapper;
	private final PlatformPayOrderMapper platformPayOrderMapper;
	private final PlatformBindOrderMapper bindOrderMapper;
	private final PlatformRefundOrderMapper             platformRefundOrderMapper;
	private final PlatformOpLogMapper opLogMapper;
	/**
	 * 处理三方回调入口。
	 *
	 * @param channelCode 通道标识（从 URL 路径参数取，如 /api/callback/PAY/CHANNEL_A）
	 * @param opType      回调业务场景，允许为空；为空时沿用历史兜底路由
	 * @param rawBody     原始请求体（JSON / XML / Form）
	 * @return 通道要求的 ACK 报文字符串
	 */
	@Transactional
	public String handleCallback(String channelCode, OpType opType, String rawBody) {
		// ── Step 1：原始报文先落库（独立事务，无论后续是否报错都保留审计记录） ──────────
		Long logId = saveRawLog(channelCode, rawBody, opType);

		// ── Step 2：获取 Adapter 和通道配置 ────────────────────────────────────────────
		PaymentChannelAdapter adapter;
		PlatformChannelConfig config;
		try {
			ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(channelCode);
			adapter = ac.getAdapter();
			config = ac.getConfig();
		} catch (ChannelNotFoundException e) {
			log.error("[platform] [Callback] 未知渠道: {}", channelCode);
			updateLogResult(logId, null, ChannelResult.Status.FAILED.name(), "UNKNOWN_CHANNEL", "通道不存在: " + channelCode);
			return "FAIL";
		}

		//TODO:增加ip白名单验证

		// ── Step 3：验签 + 解析为标准 ChannelResult ─────────────────────────────────────────────
		ChannelResult result;
		try {
			result = adapter.parseCallback(opType, rawBody, config);
		} catch (Exception e) {
			// 验签失败或报文格式不合法：告知通道失败，防止重复推送堆积
			log.error("[platform] [Callback] 解析失败: channel={}, opType={}: {}", channelCode, opType, e.getMessage(), e);
			updateLogResult(logId, null, ChannelResult.Status.FAILED.name(), "SIGN_FAIL", e.getMessage());
			return adapter.callbackAck(false, rawBody);
		}

		log.info("[platform] [Callback] 解析成功: channel={}, opType={}, traceNo={}, status={}",
				channelCode, opType, result.getChannelTraceNo(), result.getStatus());

		// ── Step 4：路由到业务单 → 写入结果入箱 → 触发即时消费 ────────────────────────────────────────
		String bizNo = null;
		OpType resolvedOpType = opType;
		OpLogType opLogType = callbackOpLogType(opType);
		try {
			RouteResult route = resolveBizRoute(opType, result);
			bizNo = route.bizNo;
			// 路由可能纠正 opType（例如从 null 推断为 PAY）
			if (route.opType != null) {
				resolvedOpType = route.opType;
				opLogType = callbackOpLogType(route.opType);
			}
			// 尝试用 traceNo 补全缺失的 bizNo
			bizNo = fallbackBizNo(resolvedOpType, bizNo, result);
			// 写入结果入箱，去重防重放
			String eventId = platformResultInboxService.enqueueCallbackResult(channelCode, resolvedOpType, rawBody, result,
					bizNo, logId != null ? String.valueOf(logId) : null);
			// 事务提交后立即触发消费，缩短回调到账延迟
			platformResultInboxConsumer.consumeImmediatelyAfterCommit(eventId);
		} catch (Exception e) {
			log.error("[platform] [Callback] 入箱失败: {}", e.getMessage(), e);
			updateLogResult(logId, bizNo, ChannelResult.Status.FAILED.name(), "INBOX_ERROR", e.getMessage());
			return adapter.callbackAck(false, rawBody);
		}

		try {
			// 回调已成功入箱，即使业务归属未解析也告知通道成功，避免通道重推
			if (resolvedOpType == null && opType == null && bizNo == null) {
				log.warn("[platform] [Callback] 回调已入箱，但暂未解析业务归属: channel={}, traceNo={}",
						channelCode, result.getChannelTraceNo());
			}
		} catch (Exception e) {
			log.warn("[platform] [Callback] 回调后置处理异常: {}", e.getMessage(), e);
		}

		// ── Step 5：更新 OpLog 解析结果（独立事务，不影响主流程成功响应） ─────────────────────────────────────
		updateLogFull(logId, bizNo, opLogType, result);

		// 返回通道要求的成功 ACK 报文
		return adapter.callbackAck(true, rawBody);
	}

	/**
	 * 根据回调结果解析业务归属。
	 *
	 * @param opType 回调业务类型
	 * @param result 通道标准结果
	 * @return 业务归属结果
	 */
	private RouteResult resolveBizRoute(OpType opType, ChannelResult result) {
		String traceNo = result.getTraceNo();
		String channelTraceNo = result.getChannelTraceNo();
		// 两个流水号均为空，无法路由
		if (StringUtils.isBlank(channelTraceNo) && StringUtils.isBlank(traceNo)) {
			log.info("[platform] [Callback] 回调结果中缺失 traceNo 或 channelTraceNo");
			return new RouteResult(null, null);
		}

		// opType 已知时精确匹配对应表，效率更高
		if (opType != null && StringUtils.isNotBlank(channelTraceNo)) {
			return routeByOpType(opType, channelTraceNo, result);
		}

		// opType 未知：按优先级顺序对各业务表做兜底匹配（代付 > 支付 > 绑卡 > 退款）
		// 尝试匹配代付流水
		Optional<PlatformPayoutOrderDO> payoutOpt = platformPayoutOrderMapper.selectByPayoutNo(traceNo);
		if (payoutOpt.isPresent()) {
			PlatformPayoutOrderDO payoutRecord = payoutOpt.get();
			log.info("[platform] [Callback] 兜底匹配到代付流水: payoutNo={}", payoutRecord.getPayoutNo());
			return new RouteResult(payoutRecord.getPayoutNo(), OpType.PAYOUT);
		}

		// 尝试匹配支付流水
		Optional<PlatformPayOrderDO> payOpt = platformPayOrderMapper.selectByPayNo(traceNo);
		if (payOpt.isPresent()) {
			PlatformPayOrderDO payOrder = payOpt.get();
			log.info("[platform] [Callback] 兜底匹配到支付流水: payNo={}", payOrder.getPayNo());
			return new RouteResult(payOrder.getPayNo(), OpType.PAY);
		}

		// 尝试匹配绑卡订单
		Optional<PlatformBindOrderDO> bindOpt = bindOrderMapper.selectByBindOrderNo(traceNo);
		if (bindOpt.isPresent()) {
			PlatformBindOrderDO bindOrder = bindOpt.get();
			log.info("[platform] [Callback] 兜底匹配到绑卡订单: bindOrderNo={}", bindOrder.getBindOrderNo());
			return new RouteResult(bindOrder.getBindOrderNo(), OpType.BIND);
		}

		// 尝试匹配退款订单
		Optional<PlatformRefundOrderDO> refundOpt = platformRefundOrderMapper.selectByRefundNo(traceNo);
		if (refundOpt.isPresent()) {
			PlatformRefundOrderDO refundOrder = refundOpt.get();
			log.info("[platform] [Callback] 兜底匹配到退款订单: refundNo={}", refundOrder.getRefundNo());
			return new RouteResult(refundOrder.getRefundNo(), OpType.REFUND);
		}
		// 所有表均未命中，业务归属未知
		return new RouteResult(null, null);
	}

	/**
	 * 已知业务类型时按对应表精确路由。
	 *
	 * @param opType 回调业务类型
	 * @param channelTraceNo 通道流水号
	 * @param result 通道标准结果
	 * @return 业务归属结果
	 */
	private RouteResult routeByOpType(OpType opType, String channelTraceNo, ChannelResult result) {
		switch (opType) {
			case PAYOUT:
				Optional<PlatformPayoutOrderDO> payoutOpt = platformPayoutOrderMapper.selectByChannelTraceNo(channelTraceNo);
				if (payoutOpt.isPresent()) {
					PlatformPayoutOrderDO payoutRecord = payoutOpt.get();
					log.info("[platform] [Callback] 匹配到代付流水: payoutNo={}", payoutRecord.getPayoutNo());
					return new RouteResult(payoutRecord.getPayoutNo(), OpType.PAYOUT);
				}
				if (StringUtils.isNotBlank(result.getTraceNo())) {
					Optional<PlatformPayoutOrderDO> payoutByBizNo = platformPayoutOrderMapper.selectByPayoutNo(result.getTraceNo());
					if (payoutByBizNo.isPresent()) {
						PlatformPayoutOrderDO payoutRecord = payoutByBizNo.get();
						log.info("[platform] [Callback] 按业务单号兜底匹配到代付流水: payoutNo={}", payoutRecord.getPayoutNo());
						return new RouteResult(payoutRecord.getPayoutNo(), OpType.PAYOUT);
					}
				}
				break;
			case PAY:
				Optional<PlatformPayOrderDO> payOpt = platformPayOrderMapper.selectByChannelTraceNo(channelTraceNo);
				if (payOpt.isPresent()) {
					PlatformPayOrderDO payOrder = payOpt.get();
					log.info("[platform] [Callback] 匹配到支付流水: payNo={}", payOrder.getPayNo());
					return new RouteResult(payOrder.getPayNo(), OpType.PAY);
				}
				if (StringUtils.isNotBlank(result.getTraceNo())) {
					Optional<PlatformPayOrderDO> payByBizNo = platformPayOrderMapper.selectByPayNo(result.getTraceNo());
					if (payByBizNo.isPresent()) {
						PlatformPayOrderDO payOrder = payByBizNo.get();
						log.info("[platform] [Callback] 按业务单号兜底匹配到支付流水: payNo={}", payOrder.getPayNo());
						return new RouteResult(payOrder.getPayNo(), OpType.PAY);
					}
				}
				break;
			case BIND:
				Optional<PlatformBindOrderDO> bindOpt = bindOrderMapper.selectByChannelTraceNo(channelTraceNo);
				if (bindOpt.isPresent()) {
					PlatformBindOrderDO bindOrder = bindOpt.get();
					log.info("[platform] [Callback] 匹配到绑卡订单: bindOrderNo={}", bindOrder.getBindOrderNo());
					return new RouteResult(bindOrder.getBindOrderNo(), OpType.BIND);
				}
				if (StringUtils.isNotBlank(result.getTraceNo())) {
					Optional<PlatformBindOrderDO> bindByBizNo = bindOrderMapper.selectByBindOrderNo(result.getTraceNo());
					if (bindByBizNo.isPresent()) {
						PlatformBindOrderDO bindOrder = bindByBizNo.get();
						log.info("[platform] [Callback] 按业务单号兜底匹配到绑卡订单: bindOrderNo={}", bindOrder.getBindOrderNo());
						return new RouteResult(bindOrder.getBindOrderNo(), OpType.BIND);
					}
				}
				break;
			case REFUND:
				Optional<PlatformRefundOrderDO> refundOpt = platformRefundOrderMapper.selectByChannelTraceNo(channelTraceNo);
				if (refundOpt.isPresent()) {
					PlatformRefundOrderDO refundOrder = refundOpt.get();
					log.info("[platform] [Callback] 匹配到退款订单: refundNo={}", refundOrder.getRefundNo());
					return new RouteResult(refundOrder.getRefundNo(), OpType.REFUND);
				}
				if (StringUtils.isNotBlank(result.getTraceNo())) {
					Optional<PlatformRefundOrderDO> refundByBizNo = platformRefundOrderMapper.selectByRefundNo(result.getTraceNo());
					if (refundByBizNo.isPresent()) {
						PlatformRefundOrderDO refundOrder = refundByBizNo.get();
						log.info("[platform] [Callback] 按业务单号兜底匹配到退款订单: refundNo={}", refundOrder.getRefundNo());
						return new RouteResult(refundOrder.getRefundNo(), OpType.REFUND);
					}
				}
				break;
			default:
				break;
		}

		log.warn("[platform] [Callback] 未匹配到业务单据: opType={}, traceNo={}", opType, channelTraceNo);
		return new RouteResult(null, opType);
	}

	/**
	 * 使用 traceNo 对业务单号做兜底补全。
	 *
	 * @param opType 回调业务类型
	 * @param bizNo 已解析出的业务单号
	 * @param result 通道标准结果
	 * @return 可用的业务单号
	 */
	private String fallbackBizNo(OpType opType, String bizNo, ChannelResult result) {
		if (StringUtils.isNotBlank(bizNo) || opType == null || result == null) {
			return bizNo;
		}
		String traceNo = result.getTraceNo();
		if (StringUtils.isBlank(traceNo)) {
			return null;
		}
		switch (opType) {
			case PAY:
			case BIND:
			case REFUND:
			case PAYOUT:
				return traceNo;
			default:
				return bizNo;
		}
	}

	/**
	 * 记录原始回调报文。
	 *
	 * @param channelCode 通道编码
	 * @param rawBody 原始报文
	 * @param opType 回调业务类型
	 * @return 操作日志主键
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Long saveRawLog(String channelCode, String rawBody, OpType opType) {
		PlatformOpLogDO opLog = PlatformOpLogDO.builder()
				.channelCode(channelCode)
				.reqSource(OpLogSourceMode.CHANNEL)
				.bizRequest(rawBody)      // 回调报文存 channelResponse
				.resultStatus(ChannelResult.Status.PROCESSING)    // 解析前先标 PROCESSING
				.opType(callbackOpLogType(opType))
				.traceId(channelCode)
				.serverIp(getLocalIp())
				.build();
		opLogMapper.insert(opLog);
		return opLog.getId();
	}

	/**
	 * 更新回调日志的处理结果摘要。
	 *
	 * @param logId 操作日志主键
	 * @param bizNo 业务单号
	 * @param resultStatus 处理状态
	 * @param failCode 失败码
	 * @param failMsg 失败原因
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void updateLogResult(Long logId, String bizNo, String resultStatus,
	                            String failCode, String failMsg) {
		if (logId == null) return;
		opLogMapper.updateChannelResponse(logId, null, resultStatus, failCode, failMsg, 0);
	}

	/**
	 * 更新回调日志的完整解析结果。
	 *
	 * @param logId 操作日志主键
	 * @param bizNo 业务单号
	 * @param opType 操作日志类型
	 * @param result 通道标准结果
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void updateLogFull(Long logId, String bizNo, OpLogType opType, ChannelResult result) {
		if (logId == null) return;

		// 补充 bizNo 和 opType（通过 updateById）
		if (bizNo != null || opType != null) {
			PlatformOpLogDO update = new PlatformOpLogDO();
			update.setId(logId);
			update.setBizNo(bizNo);
			update.setOpType(opType);
			opLogMapper.updateById(update);
		}

		// 补充结果状态
		opLogMapper.updateChannelResponse(
				logId,
				result.getRawResponse().toString(),
				result.getStatus().name(),
				result.getFailCode(),
				result.getFailMsg(),
				0                                        // 回调场景无三方耗时
		);
	}

	/**
	 * 将业务类型映射为回调场景日志类型。
	 *
	 * @param opType 业务类型
	 * @return 对应的回调日志类型
	 */
	private OpLogType callbackOpLogType(OpType opType) {
		if (opType == null) {
			return null;
		}
		switch (opType) {
			case BIND:
				return OpLogType.BIND_CALLBACK;
			case PAY:
				return OpLogType.PAY_CALLBACK;
			case REFUND:
				return OpLogType.REFUND_CALLBACK;
			case PAYOUT:
				return OpLogType.PAYOUT_CALLBACK;
			default:
				return null;
		}
	}

	/**
	 * 获取本机 IP，作为回调原始日志来源标识。
	 *
	 * @return 本机 IP；解析失败时返回 {@code unknown}
	 */
	private String getLocalIp() {
		try {
			return InetAddress.getLocalHost().getHostAddress();
		} catch (Exception e) {
			return "unknown";
		}
	}

	/**
	 * 路由结果：匹配到的业务单号 + 操作类型
	 */
	@lombok.Data
	/**
	 * 回调业务归属结果。
	 */
	public static class RouteResult {

		/**
		 * 匹配到的业务单号
		 */
		private String bizNo;
		/**
		 * 匹配到的操作类型
		 */
		private OpType opType;

		public RouteResult(String bizNo, OpType opType) {
			this.bizNo = bizNo;
			this.opType = opType;
		}
	}

}
