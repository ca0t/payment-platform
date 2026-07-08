package com.pay.service.refund.result;

import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.RefundNextAction;
import com.pay.service.support.PlatformNextActionResolver;

import java.util.Objects;

/**
 * 退款服务结果。
 */
@lombok.Data
@lombok.Builder
public class RefundResult {
	/**
	 * 退款单号
	 */
	private String refundNo;
	/**
	 * 当前结果状态
	 */
	private ChannelResult.Status status;
	/**
	 * 前端下一步应执行的操作。
	 * 前端应直接依赖此字段驱动 UI，无需自行从 status 推断。
	 */
	private RefundNextAction nextAction;
	/**
	 * 展示给调用方的结果说明
	 */
	private String message;

	public static RefundResult from(String refundNo, ChannelResult r) {
		RefundNextAction nextAction = PlatformNextActionResolver.resolveRefundNextAction(
				r == null ? null : r.getStatus(),
				r == null ? null : r.getAction());
		return RefundResult.builder()
				.refundNo(refundNo)
				.status(r == null ? null : r.getStatus())
				.nextAction(nextAction)
				.message(resolveMessage(r == null ? null : r.getStatus(), nextAction))
				.build();
	}

	public static RefundResult fromStored(String refundNo, ChannelResult.Status status, RefundNextAction nextAction) {
		return RefundResult.builder()
				.refundNo(refundNo)
				.status(status)
				.nextAction(nextAction)
				.message(resolveMessage(status, nextAction))
				.build();
	}

	private static String resolveMessage(ChannelResult.Status status, RefundNextAction nextAction) {
		if (Objects.equals(ChannelResult.Status.SUCCESS, status)) {
			return "退款成功";
		}
		if (Objects.equals(ChannelResult.Status.FAILED, status)) {
			return "退款失败";
		}
		if (Objects.equals(RefundNextAction.POLL, nextAction)) {
			return "退款处理中";
		}
		return "退款处理中";
	}
}
