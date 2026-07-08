package com.pay.service.payout.result;

import com.pay.channel.ChannelResult;
import lombok.Builder;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;

import java.util.Objects;

/**
 * 代付服务结果。
 */
@Data
@Builder
public class PayoutResult {
	/**
	 * 代付单号
	 */
	private String payoutNo;
	/**
	 * 业务代付单号
	 */
	private String bizOrderNo;
	/**
	 * 当前结果状态
	 */
	private ChannelResult.Status status;
	/**
	 * 前端下一步应执行的操作。
	 */
	private ChannelResult.Action nextAction;
	/**
	 * 展示给调用方的结果说明
	 */
	private String message;
	/**
	 * 当前挂起所在通道
	 */
	private String currentChannelCode;
	/**
	 * 三方渠道流水号
	 */
	private String channelTraceNo;
	/**
	 * 通道失败码或标准状态码
	 */
	private String code;

	/**
	 * 根据通道返回构造对外结果，统一补全默认动作和文案。
	 */
	public static PayoutResult from(String payoutNo, String bizOrderNo, String channelCode, ChannelResult result) {
		ChannelResult.Status status = result == null ? null : result.getStatus();
		ChannelResult.Action nextAction = resolveAction(result);
		String failMsg = result == null ? null : result.getFailMsg();
		return PayoutResult.builder()
				.payoutNo(payoutNo)
				.bizOrderNo(bizOrderNo)
				.status(status)
				.nextAction(nextAction)
				.message(resolveMessage(status, nextAction, failMsg))
				.currentChannelCode(result == null || StringUtils.isBlank(result.getChannelCode()) ? channelCode : result.getChannelCode())
				.channelTraceNo(result == null ? null : result.getChannelTraceNo())
				.code(resolveCode(status, result == null ? null : result.getFailCode()))
				.build();
	}

	public static PayoutResult fromStored(String payoutNo, String bizOrderNo, String channelCode,
	                                      String channelTraceNo, ChannelResult.Status status) {
		ChannelResult.Action nextAction = Objects.equals(ChannelResult.Status.PROCESSING, status)
				? ChannelResult.Action.POLL
				: ChannelResult.Action.NONE;
		return PayoutResult.builder()
				.payoutNo(payoutNo)
				.bizOrderNo(bizOrderNo)
				.status(status)
				.nextAction(nextAction)
				.message(resolveMessage(status, nextAction, null))
				.currentChannelCode(channelCode)
				.channelTraceNo(channelTraceNo)
				.code(resolveCode(status, null))
				.build();
	}

	private static ChannelResult.Action resolveAction(ChannelResult result) {
		if (result == null || !Objects.equals(result.getStatus(), ChannelResult.Status.PROCESSING)) {
			return ChannelResult.Action.NONE;
		}
		return result.getAction() == null ? ChannelResult.Action.POLL : result.getAction();
	}

	private static String resolveMessage(ChannelResult.Status status, ChannelResult.Action nextAction, String failMsg) {
		if (Objects.equals(ChannelResult.Status.SUCCESS, status)) {
			return "代付成功";
		}
		if (Objects.equals(ChannelResult.Status.FAILED, status)) {
			return StringUtils.defaultIfBlank(failMsg, "代付失败");
		}
		if (Objects.equals(ChannelResult.Action.POLL, nextAction)) {
			return "代付处理中";
		}
		return "代付请求已提交";
	}

	private static String resolveCode(ChannelResult.Status status, String failCode) {
		if (Objects.equals(ChannelResult.Status.FAILED, status) && StringUtils.isNotBlank(failCode)) {
			return failCode;
		}
		return status == null ? null : status.name();
	}
}
