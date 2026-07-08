package com.pay.service.result;

import com.alibaba.fastjson2.JSON;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.domain.entity.PlatformBindOrderDO;
import com.pay.domain.enums.action.BindNextAction;
import com.pay.domain.enums.action.PayNextAction;
import com.pay.domain.enums.action.RefundNextAction;
import com.pay.domain.enums.type.OpType;
import com.pay.exception.PaymentException;
import com.pay.mapper.PlatformPayOrderMapper;
import com.pay.mapper.PlatformPayoutOrderMapper;
import com.pay.mapper.PlatformRefundOrderMapper;
import com.pay.mapper.PlatformBindOrderMapper;
import com.pay.service.pay.PlatformPaymentService;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.support.PlatformNextActionResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 结果状态机处理器。
 *
 * <p>核心规则：
 * <ul>
 *   <li>所有支付、绑卡、退款、代付状态流转都必须经过此处理器。</li>
 *   <li>业务层不直接改订单状态，终态订单也不会被重复推进。</li>
 *   <li>这里只负责状态推进和 nextAction 计算，不直接执行补偿、通知等副作用。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformResultProcessor {

	private final PlatformPayOrderMapper platformPayOrderMapper;
	private final PlatformBindOrderMapper bindOrderMapper;
	private final PlatformRefundOrderMapper platformRefundOrderMapper;
	private final PlatformPayoutOrderMapper platformPayoutOrderMapper;

	// ─── Pay ──────────────────────────────────────────────────────────────

	/**
	 * 推进支付订单状态。
	 *
	 * @param payNo 支付单号
	 * @param result 通道标准结果
	 * @return 状态机处理结果
	 */
	@Transactional
	public PlatformProcessResult processPayResult(String payNo, ChannelResult result) {
		if (result == null) {
			throw new PaymentException("INVALID_RESULT", "支付通道返回结果为空: " + payNo);
		}

		PlatformPayOrderDO payOrder = platformPayOrderMapper.selectByPayNo(payNo)
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "支付流水不存在: " + payNo));

		if (isFinalState(payOrder.getStatus(), ChannelResult.Status.SUCCESS, ChannelResult.Status.FAILED)
				&& !Objects.equals(PlatformPaymentService.CANCEL_FAIL_CODE_EXPIRED, payOrder.getFailCode())) {
			log.info("[platform] [状态机] 支付流水已终态：payNo={}, status={}", payNo, payOrder.getStatus());
			return PlatformProcessResult.ignored(payNo, OpType.PAY);
		}

		// PROCESSING 时 action 为 null 时默认轮询
		ChannelResult.Action action = normalizeProcessingAction(result, ChannelResult.Action.POLL);
		int updated;
		switch (result.getStatus()) {
			case SUCCESS:
				// 支付成功：更新终态、记录成功时间和通道流水号
				updated = platformPayOrderMapper.updateToSuccess(payNo, LocalDateTime.now(), result.getChannelTraceNo(),
						result.getRedirectUrl(), resolveSceneParams(result));
				return PlatformProcessResult.builder()
						.bizNo(payNo)
						.opType(OpType.PAY)
						.stateChanged(updated > 0)
						// 成功时携带账单号和金额，用于后续累计账单已付金额
						.bizBillNo(updated > 0 ? payOrder.getBizBillNo() : null)
						.amountDelta(updated > 0 ? payOrder.getThisAmount() : null)
						.build();
			case FAILED:
				// 支付失败：更新终态，保留失败码和失败原因
				updated = platformPayOrderMapper.updateToFailed(payNo, result.getChannelTraceNo(),
						result.getFailCode() != null ? result.getFailCode() : "CHANNEL_FAIL", result.getFailMsg(),
						result.getRedirectUrl(), resolveSceneParams(result));
				return PlatformProcessResult.builder()
						.bizNo(payNo)
						.opType(OpType.PAY)
						.stateChanged(updated > 0)
						.build();
			case PROCESSING:
				// 处理中：根据 action 细分场景
				switch (action) {
					case POLL:
					case NONE:
					case OAUTH:
					case REDIRECT:
						// 需要轮询或跳转：注册补偿任务以保证最终收口
						updated = platformPayOrderMapper.updateStatusAndTraceNo(payNo, "PROCESSING",
								PlatformNextActionResolver.resolvePayNextAction(result.getStatus(), action).name(),
								result.getChannelTraceNo(), result.getRedirectUrl(), resolveSceneParams(result));
						return PlatformProcessResult.builder()
								.bizNo(payNo)
								.opType(OpType.PAY)
								.stateChanged(updated > 0)
								.registerCompensation(updated > 0)
								.build();
					case INPUT_CODE:
						// 需要用户输入短信验证码：不注册补偿，等待用户主动触发 confirmPay
						updated = platformPayOrderMapper.updateStatusAndTraceNo(payNo, "PROCESSING",
								PayNextAction.INPUT_CODE.name(), result.getChannelTraceNo(),
								result.getRedirectUrl(), resolveSceneParams(result));
						return PlatformProcessResult.builder()
								.bizNo(payNo)
								.opType(OpType.PAY)
								.stateChanged(updated > 0)
								.build();
					default:
						// 未知动作：降级为 POLL，注册补偿保底
						log.warn("[platform] [状态机] 未识别的支付动作，回退为轮询: payNo={}, action={}", payNo, action);
						updated = platformPayOrderMapper.updateStatusAndTraceNo(payNo, "PROCESSING", PayNextAction.POLL.name(),
								result.getChannelTraceNo(), result.getRedirectUrl(), resolveSceneParams(result));
						return PlatformProcessResult.builder()
								.bizNo(payNo)
								.opType(OpType.PAY)
								.stateChanged(updated > 0)
								.registerCompensation(updated > 0)
								.build();
				}
			default:
				log.info("[platform] [状态机] 未知的支付状态: {}", result.getStatus());
				return PlatformProcessResult.ignored(payNo, OpType.PAY);
		}
	}

	// ─── Bind ─────────────────────────────────────────────────────────────

	/**
	 * 推进绑卡子单状态。
	 *
	 * @param bindOrderNo 绑卡子单号
	 * @param result 通道标准结果
	 * @return 状态机处理结果
	 */
	@Transactional
	public PlatformProcessResult processBindResult(String bindOrderNo, ChannelResult result) {
		if (result == null) {
			throw new PaymentException("INVALID_RESULT", "绑卡通道返回结果为空: " + bindOrderNo);
		}

		PlatformBindOrderDO bindOrder = bindOrderMapper.selectByBindOrderNo(bindOrderNo)
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "绑卡订单不存在: " + bindOrderNo));

		if (isFinalState(bindOrder.getStatus(), ChannelResult.Status.SUCCESS, ChannelResult.Status.FAILED)) {
			log.info("[platform] [状态机] 绑卡订单已终态：bindOrderNo={}, status={}", bindOrderNo, bindOrder.getStatus());
			return PlatformProcessResult.ignored(bindOrderNo, OpType.BIND);
		}

		ChannelResult.Action action = normalizeProcessingAction(result, ChannelResult.Action.POLL);
		int updated;
		switch (result.getStatus()) {
			case SUCCESS:
				updated = bindOrderMapper.updateToSuccess(bindOrderNo, result.getAuthCode(), result.getChannelTraceNo(),
						result.getRedirectUrl(), resolveSceneParams(result));
				return PlatformProcessResult.builder()
						.bizNo(bindOrderNo)
						.opType(OpType.BIND)
						.stateChanged(updated > 0)
						.advanceBindGroup(updated > 0)
						.build();
			case FAILED:
				updated = bindOrderMapper.updateToFailed(bindOrderNo, result.getFailMsg(),
						result.getRedirectUrl(), resolveSceneParams(result));
				return PlatformProcessResult.builder()
						.bizNo(bindOrderNo)
						.opType(OpType.BIND)
						.stateChanged(updated > 0)
						.advanceBindGroup(updated > 0)
						.build();
			case PROCESSING:
				switch (action) {
					case POLL:
					case NONE:
					case OAUTH:
					case REDIRECT:
						updated = bindOrderMapper.updateStatusAndTraceNo(bindOrderNo, "PROCESSING",
								PlatformNextActionResolver.resolveBindNextAction(result, bindOrder.getBindMode()).name(),
								result.getChannelTraceNo(), result.getRedirectUrl(), resolveSceneParams(result));
						return PlatformProcessResult.builder()
								.bizNo(bindOrderNo)
								.opType(OpType.BIND)
								.stateChanged(updated > 0)
								.registerCompensation(updated > 0)
								.advanceBindGroup(updated > 0)
								.build();
					case INPUT_CODE:
						updated = bindOrderMapper.updateStatusAndTraceNo(bindOrderNo, "PROCESSING",
								BindNextAction.INPUT_CODE.name(), result.getChannelTraceNo(),
								result.getRedirectUrl(), resolveSceneParams(result));
						return PlatformProcessResult.builder()
								.bizNo(bindOrderNo)
								.opType(OpType.BIND)
								.stateChanged(updated > 0)
								.registerCompensation(updated > 0)
								.advanceBindGroup(updated > 0)
								.build();
					default:
						log.warn("[platform] [状态机] 未识别的绑卡动作，回退为轮询: bindOrderNo={}, action={}", bindOrderNo, action);
						updated = bindOrderMapper.updateStatusAndTraceNo(bindOrderNo, "PROCESSING",
								BindNextAction.POLL.name(),
								result.getChannelTraceNo(), result.getRedirectUrl(), resolveSceneParams(result));
						return PlatformProcessResult.builder()
								.bizNo(bindOrderNo)
								.opType(OpType.BIND)
								.stateChanged(updated > 0)
								.registerCompensation(updated > 0)
								.advanceBindGroup(updated > 0)
								.build();
				}
			default:
				log.info("[platform] [状态机] 未知的绑卡状态: {}", result.getStatus());
				return PlatformProcessResult.ignored(bindOrderNo, OpType.BIND);
		}
	}

	// ─── Refund ───────────────────────────────────────────────────────────

	/**
	 * 推进退款订单状态。
	 *
	 * @param refundNo 退款单号
	 * @param result 通道标准结果
	 * @return 状态机处理结果
	 */
	@Transactional
	public PlatformProcessResult processRefundResult(String refundNo, ChannelResult result) {
		if (result == null) {
			throw new PaymentException("INVALID_RESULT", "退款通道返回结果为空: " + refundNo);
		}

		PlatformRefundOrderDO refundOrder = platformRefundOrderMapper.selectByRefundNo(refundNo)
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "退款订单不存在: " + refundNo));

		if (Objects.equals(refundOrder.getStatus(), ChannelResult.Status.SUCCESS)) {
			return PlatformProcessResult.ignored(refundNo, OpType.REFUND);
		}
		if (Objects.equals(refundOrder.getStatus(), ChannelResult.Status.FAILED))
			return PlatformProcessResult.ignored(refundNo, OpType.REFUND);

		RefundNextAction nextAction = PlatformNextActionResolver.resolveRefundNextAction(result.getStatus(), result.getAction());
		int updated = platformRefundOrderMapper.updateStatus(refundNo, result.getStatus().name(), nextAction.name(), result.getChannelTraceNo());
		String bizBillNo = null;
		if (updated > 0 && Objects.equals(result.getStatus(), ChannelResult.Status.SUCCESS)) {
			// 退款成功：同步将原支付单标记为已退款
			platformPayOrderMapper.markRefundSuccess(refundOrder.getPayNo());
			// 拿到账单号，用于后续从账单会话中减去退款金额
			bizBillNo = platformPayOrderMapper.selectByPayNo(refundOrder.getPayNo())
					.map(PlatformPayOrderDO::getBizBillNo)
					.orElse(null);
		}
		return PlatformProcessResult.builder()
				.bizNo(refundNo)
				.opType(OpType.REFUND)
				.stateChanged(updated > 0)
				// 处理中时注册补偿，保证退款最终收口
				.registerCompensation(updated > 0 && Objects.equals(result.getStatus(), ChannelResult.Status.PROCESSING))
				.bizBillNo(bizBillNo)
				// 退款成功时金额增量为负数，表示从账单已付金额中扣除
				.amountDelta(updated > 0 && Objects.equals(result.getStatus(), ChannelResult.Status.SUCCESS)
						? -refundOrder.getRefundAmount() : null)
				.build();
	}

	// ─── Payout ───────────────────────────────────────────────────────────

	/**
	 * 推进代付订单状态。
	 *
	 * @param payoutNo 代付单号
	 * @param result 通道标准结果
	 * @return 状态机处理结果
	 */
	@Transactional
	public PlatformProcessResult processPayoutResult(String payoutNo, ChannelResult result) {
		if (result == null) {
			throw new PaymentException("INVALID_RESULT", "代付通道返回结果为空: " + payoutNo);
		}

		int updated = platformPayoutOrderMapper.updateStatus(
				payoutNo,
				result.getStatus().name(),
				result.getChannelTraceNo(),
				result.getFailCode(),
				result.getFailMsg()
		);
		return PlatformProcessResult.builder()
				.bizNo(payoutNo)
				.opType(OpType.PAYOUT)
				.stateChanged(updated > 0)
				.registerCompensation(updated > 0 && Objects.equals(result.getStatus(), ChannelResult.Status.PROCESSING))
				.build();
	}

	private boolean isFinalState(ChannelResult.Status current, ChannelResult.Status... finals) {
		for (ChannelResult.Status f : finals) {
			if (Objects.equals(f, current)) {
				return true;
			}
		}
		return false;
	}

	private ChannelResult.Action normalizeProcessingAction(ChannelResult result, ChannelResult.Action defaultAction) {
		if (result == null || !Objects.equals(result.getStatus(), ChannelResult.Status.PROCESSING)) {
			return ChannelResult.Action.NONE;
		}
		return result.getAction() == null ? defaultAction : result.getAction();
	}

	private String resolveSceneParams(ChannelResult result) {
		if (result == null) {
			return null;
		}
		if (StringUtils.isNotBlank(result.getJsApiParams())) {
			return result.getJsApiParams();
		}
		return ObjectUtils.isEmpty(result.getExtResponse()) ? null : JSON.toJSONString(result.getExtResponse());
	}
}
