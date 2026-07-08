package com.pay.service.inbox;

import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformBindOrderDO;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.domain.entity.PlatformPayoutOrderDO;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.domain.entity.PlatformResultInboxDO;
import com.pay.domain.enums.type.OpType;
import com.pay.domain.enums.type.ResultInboxSourceType;
import com.pay.exception.PaymentException;
import com.pay.idempotent.IdempotentKeyGenerator;
import com.pay.idempotent.PlatformIdempotentService;
import com.pay.mapper.PlatformBindOrderMapper;
import com.pay.mapper.PlatformCompensationTaskMapper;
import com.pay.mapper.PlatformPayOrderMapper;
import com.pay.mapper.PlatformPayoutOrderMapper;
import com.pay.mapper.PlatformRefundOrderMapper;
import com.pay.service.compensation.PlatformCompensationService;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.result.PlatformResultProcessor;
import com.pay.service.result.PlatformResultSideEffectService;
import com.pay.service.bind.PlatformBindService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.net.InetAddress;
import java.util.List;
import java.util.Optional;

/**
 * 结果入箱消费器。
 *
 * <p>职责：
 * <ul>
 *   <li>统一承接“回调即时消费”和“调度批量消费”两条入口。</li>
 *   <li>将入箱事件恢复为业务结果，并路由到对应状态机。</li>
 *   <li>统一执行副作用、补偿回写和失败重试。</li>
 *   <li>在回调失败终态时释放支付与代付幂等标记。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformResultInboxConsumer {

	private final PlatformResultInboxService platformResultInboxService;
	private final PlatformResultProcessor platformResultProcessor;
	private final PlatformResultSideEffectService platformResultSideEffectService;
	private final PlatformBindService bindService;
	private final PlatformCompensationService platformCompensationService;
	private final PlatformCompensationTaskMapper platformCompensationTaskMapper;
	private final PlatformPayOrderMapper platformPayOrderMapper;
	private final PlatformBindOrderMapper bindOrderMapper;
	private final PlatformRefundOrderMapper platformRefundOrderMapper;
	private final PlatformPayoutOrderMapper platformPayoutOrderMapper;
	private final PlatformIdempotentService idempotentService;
	private final PlatformTransactionManager transactionManager;

	@Value("${payment.result-inbox.poll-size:50}")
	private int pollSize;

	@Value("${payment.result-inbox.claim-seconds:60}")
	private int claimSeconds;

	/**
	 * 在事务提交后立即消费单条事件，缩短回调收口延迟。
	 *
	 * @param eventId 事件号
	 */
	public void consumeImmediatelyAfterCommit(String eventId) {
		if (StringUtils.isBlank(eventId)) {
			return;
		}
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			consumeNow(eventId);
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				consumeNowInNewTransaction(eventId);
			}
		});
	}

	/**
	 * 批量消费当前可领取的入箱事件。
	 */
	public void consumeBatch() {
		List<PlatformResultInboxDO> events = platformResultInboxService.claimBatch(consumerId(), pollSize, claimSeconds);
		if (events.isEmpty()) {
			log.info("[platform] [ResultInbox] 没有待消费事件");
			return;
		}
		for (PlatformResultInboxDO event : events) {
			processSingle(event);
		}
	}

	/**
	 * 在当前事务内立即消费指定事件。
	 *
	 * @param eventId 事件号
	 */
	@Transactional
	public void consumeNow(String eventId) {
		PlatformResultInboxDO event = platformResultInboxService.claimOneImmediate(eventId, consumerId(), claimSeconds);
		if (event == null) {
			PlatformResultInboxDO current = platformResultInboxService.getById(eventId);
			log.info("[platform] [ResultInbox] 事件不可立即消费: eventId={}, currentStatus={}, availableAt={}, claimedBy={}, claimUntil={}",
					eventId,
					current == null ? null : current.getConsumeStatus(),
					current == null ? null : current.getAvailableAt(),
					current == null ? null : current.getClaimedBy(),
					current == null ? null : current.getClaimUntil());
			return;
		}
		processSingle(event);
	}

	/**
	 * 使用新事务执行即时消费，避免回调原事务未提交时抢占失败。
	 *
	 * @param eventId 事件号
	 */
	private void consumeNowInNewTransaction(String eventId) {
		TransactionTemplate template = new TransactionTemplate(transactionManager);
		template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		template.executeWithoutResult(status -> consumeNow(eventId));
	}

	/**
	 * 消费单条入箱事件。
	 *
	 * @param event 入箱事件
	 */
	private void processSingle(PlatformResultInboxDO event) {
		try {
			// Step 1：从入箱事件恢复标准通道结果
			ChannelResult result = platformResultInboxService.deserialize(event);
			// Step 2：解析事件对应的业务单号和操作类型
			RouteTarget target = resolveTarget(event, result);
			if (target.opType == null || StringUtils.isBlank(target.bizNo)) {
				log.info("[platform] [ResultInbox] 结果事件未匹配到业务单: eventId={}", event.getEventId());
				throw new PaymentException("ROUTE_NOT_FOUND", "结果事件未匹配到业务单: " + event.getEventId());
			}

			log.info("[platform] [ResultInbox] 开始消费: eventId={}, opType={}, resultStatus={}, sourceType={}",
					event.getEventId(), target.opType, result.getStatus(), event.getSourceType());
			// Step 3：按业务类型路由到对应状态机，推进订单状态并执行副作用
			switch (target.opType) {
				case PAY:
					platformResultSideEffectService.apply(platformResultProcessor.processPayResult(target.bizNo, result), result);
					// 回调失败时释放幂等锁，允许业务重新发起支付
					releasePayIdempotentOnCallbackFailure(event, target.bizNo, result);
					break;
				case BIND:
					PlatformProcessResult bindResult = platformResultProcessor.processBindResult(target.bizNo, result);
					platformResultSideEffectService.apply(bindResult, result);
					// 绑卡状态变化时推进绑卡组整体进度
					if (bindResult.isStateChanged() && bindResult.isAdvanceBindGroup()) {
						bindService.settleGroupAfterExternalResult(target.bizNo, result);
					}
					break;
				case REFUND:
					platformResultSideEffectService.apply(platformResultProcessor.processRefundResult(target.bizNo, result), result);
					break;
				case PAYOUT:
					platformResultSideEffectService.apply(platformResultProcessor.processPayoutResult(target.bizNo, result), result);
					// 代付回调失败时释放幂等锁，允许业务重新发起代付
					releasePayoutIdempotentOnCallbackFailure(event, target.bizNo, result);
					break;
				default:
					throw new PaymentException("UNSUPPORTED_OP", "不支持的操作类型: " + target.opType);
			}

			// Step 4：若事件来源于补偿查询，同步更新补偿任务状态（重试计数/标记完成）
			if (event.getSourceType() == ResultInboxSourceType.COMPENSATION_QUERY
					&& StringUtils.isNotBlank(event.getSourceRef())) {
				Optional<PlatformCompensationTaskDO> taskOpt = platformCompensationTaskMapper.selectByTaskId(event.getSourceRef());
				taskOpt.ifPresent(task -> platformCompensationService.updateAfterQuery(task, result));
			}

			// Step 5：标记事件消费完成，防止重复消费
			platformResultInboxService.markDone(event.getEventId());
			log.info("[platform] [ResultInbox] 消费完成: eventId={}, opType={}, resultStatus={}",
					event.getEventId(), target.opType, result.getStatus());
		} catch (Exception e) {
			log.error("[platform] [ResultInbox] 消费失败: eventId={}, error={}", event.getEventId(), e.getMessage(), e);
			platformResultInboxService.markRetry(event.getEventId(),
					defaultInt(event.getRetryCount()), defaultInt(event.getMaxRetry(), 20), e.getMessage());
		}
	}

	/**
	 * 解析事件对应的业务目标。
	 *
	 * @param event 入箱事件
	 * @param result 通道标准结果
	 * @return 业务目标
	 */
	private RouteTarget resolveTarget(PlatformResultInboxDO event, ChannelResult result) {
		OpType opType = event.getOpType();
		String bizNo = event.getBizNo();
		// 快路径：事件已携带完整的业务单号和操作类型，直接命中
		if (StringUtils.isNotBlank(bizNo) && opType != null) {
			return new RouteTarget(bizNo, opType);
		}
		if (StringUtils.isBlank(bizNo)) {
			// bizNo 为空时尝试从通道结果的 traceNo 字段兜底填充
			bizNo = fallbackBizNo(opType, result);
			if (StringUtils.isNotBlank(bizNo) && opType != null) {
				return new RouteTarget(bizNo, opType);
			}
		}

		// 通过 channelTraceNo 做二次路由（opType 未知时全表扫）
		String traceNo = StringUtils.isNotBlank(event.getChannelTraceNo())
				? event.getChannelTraceNo() : result.getChannelTraceNo();
		if (StringUtils.isBlank(traceNo)) {
			// 没有任何可用的路由依据，返回空目标
			return new RouteTarget(bizNo, opType);
		}

		// 已知 opType 时精确查对应表，避免全表扫描
		if (opType != null) {
			return resolveByOpType(opType, traceNo);
		}

		// opType 未知：按业务重要性顺序兜底匹配（代付 > 支付 > 绑卡 > 退款）
		Optional<PlatformPayoutOrderDO> payoutOpt = platformPayoutOrderMapper.selectByChannelTraceNo(traceNo);
		if (payoutOpt.isPresent()) {
			return new RouteTarget(payoutOpt.get().getPayoutNo(), OpType.PAYOUT);
		}
		Optional<PlatformPayOrderDO> payOpt = platformPayOrderMapper.selectByChannelTraceNo(traceNo);
		if (payOpt.isPresent()) {
			return new RouteTarget(payOpt.get().getPayNo(), OpType.PAY);
		}
		Optional<PlatformBindOrderDO> bindOpt = bindOrderMapper.selectByChannelTraceNo(traceNo);
		if (bindOpt.isPresent()) {
			return new RouteTarget(bindOpt.get().getBindOrderNo(), OpType.BIND);
		}
		Optional<PlatformRefundOrderDO> refundOpt = platformRefundOrderMapper.selectByChannelTraceNo(traceNo);
		if (refundOpt.isPresent()) {
			return new RouteTarget(refundOpt.get().getRefundNo(), OpType.REFUND);
		}
		// 所有路由均未命中
		return new RouteTarget(null, null);
	}

	/**
	 * 已知业务类型时按对应表精确匹配业务单号。
	 */
	private RouteTarget resolveByOpType(OpType opType, String traceNo) {
		switch (opType) {
			case PAY:
				return platformPayOrderMapper.selectByChannelTraceNo(traceNo)
						.map(it -> new RouteTarget(it.getPayNo(), OpType.PAY))
						.orElse(new RouteTarget(null, opType));
			case BIND:
				return bindOrderMapper.selectByChannelTraceNo(traceNo)
						.map(it -> new RouteTarget(it.getBindOrderNo(), OpType.BIND))
						.orElse(new RouteTarget(null, opType));
			case REFUND:
				return platformRefundOrderMapper.selectByChannelTraceNo(traceNo)
						.map(it -> new RouteTarget(it.getRefundNo(), OpType.REFUND))
						.orElse(new RouteTarget(null, opType));
			case PAYOUT:
				return platformPayoutOrderMapper.selectByChannelTraceNo(traceNo)
						.map(it -> new RouteTarget(it.getPayoutNo(), OpType.PAYOUT))
						.orElse(new RouteTarget(null, opType));
			default:
				return new RouteTarget(null, opType);
		}
	}

	/**
	 * 回调明确失败时释放支付幂等标记，允许业务重新发起。
	 */
	private void releasePayIdempotentOnCallbackFailure(PlatformResultInboxDO event, String payNo, ChannelResult result) {
		boolean eligibleSource = event.getSourceType() == ResultInboxSourceType.CALLBACK
				|| event.getSourceType() == ResultInboxSourceType.COMPENSATION_QUERY;
		if (!eligibleSource || result.getStatus() != ChannelResult.Status.FAILED || StringUtils.isBlank(payNo)) {
			return;
		}
		platformPayOrderMapper.selectByPayNo(payNo).ifPresent(payOrder -> {
			String idempotentKey = buildPayIdempotentKey(payOrder);
			if (StringUtils.isBlank(idempotentKey)) {
				return;
			}
			idempotentService.clear(idempotentKey);
			log.info("[platform] [ResultInbox] 支付回调失败，已清除幂等标记: payNo={}, idempotentKey={}",
					payNo, idempotentKey);
		});
	}

	/**
	 * 基于支付订单构造幂等键。
	 */
	private String buildPayIdempotentKey(PlatformPayOrderDO payOrder) {
		if (payOrder == null) {
			return null;
		}
		return IdempotentKeyGenerator.buildPayIdempotentKey(payOrder.getBizPayNo(), payOrder.getBizBillNo());
	}

	/**
	 * 回调明确失败时释放代付幂等标记，允许业务重新发起。
	 */
	private void releasePayoutIdempotentOnCallbackFailure(PlatformResultInboxDO event, String payoutNo, ChannelResult result) {
		boolean eligibleSource = event.getSourceType() == ResultInboxSourceType.CALLBACK
				|| event.getSourceType() == ResultInboxSourceType.COMPENSATION_QUERY;
		if (!eligibleSource || result.getStatus() != ChannelResult.Status.FAILED || StringUtils.isBlank(payoutNo)) {
			return;
		}
		platformPayoutOrderMapper.selectByPayoutNo(payoutNo).ifPresent(payoutOrder -> {
			String idempotentKey = buildPayoutIdempotentKey(payoutOrder);
			if (StringUtils.isBlank(idempotentKey)) {
				return;
			}
			idempotentService.clear(idempotentKey);
			log.info("[platform] [ResultInbox] 代付回调失败，已清除幂等标记: payoutNo={}, idempotentKey={}",
					payoutNo, idempotentKey);
		});
	}

	/**
	 * 基于代付订单构造幂等键。
	 */
	private String buildPayoutIdempotentKey(PlatformPayoutOrderDO payoutOrder) {
		if (payoutOrder == null) {
			return null;
		}
		return IdempotentKeyGenerator.buildPayoutIdempotentKey(payoutOrder.getBizOrderNo());
	}

	/**
	 * 使用 traceNo 对业务单号做兜底补全。
	 */
	private String fallbackBizNo(OpType opType, ChannelResult result) {
		if (opType == null || result == null || StringUtils.isBlank(result.getTraceNo())) {
			return null;
		}
		switch (opType) {
			case PAY:
			case BIND:
			case REFUND:
			case PAYOUT:
				return result.getTraceNo();
			default:
				return null;
		}
	}

	/**
	 * 将空重试次数转为默认值。
	 */
	private int defaultInt(Integer value) {
		return defaultInt(value, 0);
	}

	/**
	 * 将空值转为指定默认值。
	 */
	private int defaultInt(Integer value, int defaultValue) {
		return value == null ? defaultValue : value;
	}

	/**
	 * 生成当前消费者实例标识。
	 */
	private String consumerId() {
		try {
			return InetAddress.getLocalHost().getHostAddress();
		} catch (Exception e) {
			return "inbox-consumer";
		}
	}

	/**
	 * 已解析出的业务目标。
	 */
	private static final class RouteTarget {
		private final String bizNo;
		private final OpType opType;

		private RouteTarget(String bizNo, OpType opType) {
			this.bizNo = bizNo;
			this.opType = opType;
		}
	}
}
