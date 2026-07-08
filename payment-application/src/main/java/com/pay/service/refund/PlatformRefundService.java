package com.pay.service.refund;


import com.pay.adapter.ChannelRegistry;
import com.pay.channel.ChannelResult;
import com.pay.channel.RefundRequest;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.domain.enums.action.RefundNextAction;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import com.pay.exception.PaymentException;
import com.pay.mapper.PlatformPayOrderMapper;
import com.pay.mapper.PlatformRefundOrderMapper;
import com.pay.oplog.PlatformOpLogService;
import com.pay.service.support.PlatformBaseService;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.result.PlatformResultProcessor;
import com.pay.service.result.PlatformResultSideEffectService;
import com.pay.service.refund.command.InitiateRefundCmd;
import com.pay.service.refund.command.QueryRefundCmd;
import com.pay.service.refund.result.RefundResult;
import com.pay.util.PlatformOrderNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 退款应用服务。
 *
 * <p>职责：
 * <ul>
 *   <li>在事务内校验支付单状态、重复退款和可退余额。</li>
 *   <li>创建退款订单并调用通道发起退款。</li>
 *   <li>支持主动查询退款结果并统一推进状态机。</li>
 * </ul>
 */

@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformRefundService extends PlatformBaseService {
	private final ChannelRegistry                       channelRegistry;
	private final PlatformOpLogService                  platformOpLogService;
	private final PlatformResultProcessor platformResultProcessor;
	private final PlatformResultSideEffectService platformResultSideEffectService;
	private final PlatformOrderNoGenerator              orderNoGen;
	private final PlatformRefundOrderMapper             platformRefundOrderMapper;
	private final PlatformPayOrderMapper platformPayOrderMapper;

	/**
	 * 发起退款。
	 *
	 * @param cmd 退款命令
	 * @return 退款结果
	 */
	@Transactional
	public RefundResult initiateRefund(InitiateRefundCmd cmd) {

		// ── Step 1：加行锁读取原支付流水，防止并发超额退款 ──────────────
		PlatformPayOrderDO payOrder = platformPayOrderMapper.selectByPayNoForUpdate(cmd.getPayNo())
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND",
						"payOrder not found: " + cmd.getPayNo()));

		// ── Step 2：校验支付单状态 ────────────────────────────────────────
		if (!Objects.equals(ChannelResult.Status.SUCCESS, payOrder.getStatus())) {
			throw new PaymentException("INVALID_STATE",
					"Cannot refund a pay record in state: " + payOrder.getStatus());
		}

		// ── Step 3：[问题4] 防止重复提交 —— 存在进行中的退款单则拒绝 ────
		if (platformRefundOrderMapper.existsActiveByPayNo(cmd.getPayNo())) {
			throw new PaymentException("REFUND_IN_PROGRESS",
					"当前支付单已有退款正在处理中，请勿重复提交: " + cmd.getPayNo());
		}

		// ── Step 4：[问题5] 累计金额校验 —— 防止多次部分退款超额 ─────────
		if (cmd.getRefundAmount() <= 0) {
			throw new PaymentException("INVALID_REFUND_AMOUNT", "退款金额必须大于 0");
		}
		long alreadyRefunded = platformRefundOrderMapper.sumRefundedAmount(cmd.getPayNo());
		long refundableAmount = payOrder.getThisAmount() - alreadyRefunded;
		if (cmd.getRefundAmount() > refundableAmount) {
			throw new PaymentException("REFUND_AMOUNT_EXCEEDED",
					String.format("退款金额超出可退余额。原始金额=%d分，已退=%d分，可退余额=%d分，本次申请=%d分",
							payOrder.getThisAmount(), alreadyRefunded,
							refundableAmount, cmd.getRefundAmount()));
		}

		// ── Step 5：创建退款单（此时持有行锁，并发请求在 Step 1 等待） ───
		String refundNo = orderNoGen.generateRefundNo();
		long logId = platformOpLogService.logBizRequest(refundNo, OpLogType.REFUND_INIT, OpLogSourceMode.BUSINESS, payOrder.getChannelCode(), cmd);


		PlatformRefundOrderDO refundOrder = new PlatformRefundOrderDO();
		refundOrder.setRefundNo(refundNo);
		refundOrder.setPayNo(cmd.getPayNo());
		refundOrder.setRefundAmount(cmd.getRefundAmount());
		refundOrder.setChannelCode(payOrder.getChannelCode());
		refundOrder.setRefundReason(cmd.getReason());
		refundOrder.setStatus(ChannelResult.Status.INIT);
		refundOrder.setAction(RefundNextAction.NONE);
		platformRefundOrderMapper.insert(refundOrder);

		// 调用 Adapter
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(payOrder.getChannelCode());
		String notifyUrl = StringUtils.defaultIfBlank(
				cmd.getNotifyUrl(),
				ac.getConfig().getRefundCallbackUrl() + ac.getConfig().getChannelCode()
		);

		RefundRequest refundReq = RefundRequest.builder()
				.refundNo(refundNo)
				.payNo(cmd.getPayNo())
				.channelTraceNo(payOrder.getChannelTraceNo())
				.originalAmount(payOrder.getThisAmount())
				.refundAmount(cmd.getRefundAmount())
				.channelCode(payOrder.getChannelCode())
				.refundOrderSnapshot(buildRefundOrderSnapshot(refundOrder))
				.payOrderSnapshot(buildPayOrderSnapshot(payOrder, null))
				.refundReason(cmd.getReason())
				.clientIp(cmd.getClientIp())
				.config(ac.getConfig())
				.notifyUrl(notifyUrl)
				.logId(logId)
				.extra(cmd.getExtra())
				.build();

		ChannelResult channelResult = execute(logId, () -> ac.getAdapter().initiateRefund(refundReq));

		PlatformProcessResult platformProcessResult = platformResultProcessor.processRefundResult(refundNo, channelResult);
		platformResultSideEffectService.apply(platformProcessResult, channelResult);

		log.info("[platform] [PaymentService] 发起退款: refundNo={}, status={}", refundNo, channelResult.getStatus());
		return RefundResult.from(refundNo, channelResult);
	}

	/**
	 * 主动查询退款结果。
	 *
	 * @param cmd 退款查询命令
	 * @return 退款结果
	 */
	@Transactional
	public RefundResult queryRefund(QueryRefundCmd cmd) {
		PlatformRefundOrderDO refundOrder = platformRefundOrderMapper.selectByRefundNo(cmd.getRefundNo())
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "退款订单不存在: " + cmd.getRefundNo()));
		PlatformPayOrderDO payOrder = platformPayOrderMapper.selectByPayNo(refundOrder.getPayNo())
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "支付流水不存在: " + refundOrder.getPayNo()));

		long logId = saveLog(cmd.getRefundNo(), OpLogType.REFUND_QUERY, refundOrder.getChannelCode(), cmd, cmd.getOperatorUserId());
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(refundOrder.getChannelCode());
		RefundRequest refundReq = RefundRequest.builder()
				.refundNo(refundOrder.getRefundNo())
				.payNo(refundOrder.getPayNo())
				.channelTraceNo(refundOrder.getChannelTraceNo())
				.originalAmount(payOrder.getThisAmount())
				.refundAmount(refundOrder.getRefundAmount())
				.channelCode(refundOrder.getChannelCode())
				.refundOrderSnapshot(buildRefundOrderSnapshot(refundOrder))
				.payOrderSnapshot(buildPayOrderSnapshot(payOrder, null))
				.refundReason(refundOrder.getRefundReason())
				.logId(logId)
				.config(ac.getConfig())
				.extra(cmd.getExtra())
				.build();

		ChannelResult channelResult = execute(logId, () -> ac.getAdapter().queryRefund(refundReq));
		PlatformProcessResult platformProcessResult = platformResultProcessor.processRefundResult(refundOrder.getRefundNo(), channelResult);
		platformResultSideEffectService.apply(platformProcessResult, channelResult);

		log.info("[platform] [RefundService] 主动查询退款结果: refundNo={}, status={}",
				refundOrder.getRefundNo(), channelResult.getStatus());
		return RefundResult.from(refundOrder.getRefundNo(), channelResult);
	}

}
