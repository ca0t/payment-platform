package com.pay.service.bind.result;

import com.pay.open.admin.dto.response.BindRouteConfigResponse;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.BindNextAction;
import com.pay.domain.enums.mode.BindMode;
import com.pay.service.support.PlatformNextActionResolver;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Objects;

/**
 * 绑卡服务结果，统一承接发起、确认、查询后的对外返回。
 */
@Data
@Builder
public class BindResult {
	/**
	 * 当前关联的绑卡订单号
	 */
	private String bindOrderNo;
	/**
	 * 绑卡组号
	 */
	private String groupNo;
	/**
	 * 当前挂起所在通道
	 */
	private String currentChannelCode;
	/**
	 * 当前结果状态
	 */
	private ChannelResult.Status status;
	/**
	 * 前端下一步应执行的绑卡动作。
	 */
	private BindNextAction nextAction;
	/**
	 * 跳转绑卡场景下的目标地址
	 */
	private String redirectUrl;
	/**
	 * 展示给调用方的结果说明
	 */
	private String message;
	/**
	 * 当前组内位置，从 1 开始。
	 */
	private Integer currentRouteIndex;
	/**
	 * 已完成通道数
	 */
	private int completedChannels;
	/**
	 * 已成功通道数
	 */
	private int successChannels;
	/**
	 * 总通道数
	 */
	private int totalChannels;
	/**
	 * 创建组时返回的绑卡规则快照
	 */
	private List<BindRouteConfigResponse> bindRoutes;
	/**
	 * 绑卡组银行卡信息。
	 */
	private BindBankCardInfo bankCardInfo;

	public static BindResult from(String bindOrderNo, ChannelResult result) {
		return from(bindOrderNo, result, null);
	}

	public static BindResult from(String bindOrderNo, ChannelResult result, BindMode bindMode) {
		BindNextAction nextAction = PlatformNextActionResolver.resolveBindNextAction(result, bindMode);
		return fromStored(bindOrderNo,
				result == null ? null : result.getChannelCode(),
				result == null ? null : result.getStatus(),
				nextAction,
				result == null ? null : result.getRedirectUrl(),
				result == null ? null : result.getFailMsg());
	}

	public static BindResult fromStored(String bindOrderNo, String channelCode, ChannelResult.Status status, BindNextAction nextAction,
	                                    String redirectUrl, String failMsg) {
		return BindResult.builder()
				.bindOrderNo(bindOrderNo)
				.currentChannelCode(channelCode)
				.status(status)
				.nextAction(nextAction)
				.redirectUrl(redirectUrl)
				.message(resolveMessage(status, nextAction, failMsg))
				.build();
	}

	private static String resolveMessage(ChannelResult.Status status, BindNextAction action, String failMsg) {
		if (status == null) {
			return "绑卡处理中，请稍候";
		}
		switch (action) {
			case DONE:
				return Objects.equals(ChannelResult.Status.SUCCESS, status) ? "绑卡成功"
						: (failMsg != null ? failMsg : "绑卡失败");
			case INITIATE_RETRY:
				return failMsg != null ? failMsg : "当前通道失败，可重试或放弃";
			case POLL:
				return "绑卡处理中，请稍候";
			case INPUT_CODE:
				return "短信验证码已发送，请输入";
			case REDIRECT:
				return "请跳转至三方页面完成绑卡";
			case OAUTH:
				return "请跳转至三方页面完成授权";
			case SKIPPED:
				return failMsg != null ? failMsg : "当前通道已跳过，请继续下一通道";
			case INITIATE_NEXT:
				return "当前通道已结束，请继续下一通道";
			default:
				return "绑卡处理中，请稍候";
		}
	}
}
