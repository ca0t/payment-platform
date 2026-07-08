package com.pay.service.pay.result;

import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.PayNextAction;
import com.pay.service.support.PlatformNextActionResolver;
import org.apache.commons.lang3.ObjectUtils;

import java.util.Objects;

/**
 * 支付服务结果，统一承接发起、确认、查询等支付返回。
 */
@lombok.Data
@lombok.Builder
public class PayResult {
	/**
	 * 支付流水号
	 */
	private String payNo;
	/**
	 * 当前结果状态
	 */
	private ChannelResult.Status status;
	/**
	 * 前端下一步应执行的支付动作。
	 */
	private PayNextAction nextAction;
	/**
	 * 跳转支付场景下的目标地址
	 */
	private String redirectUrl;
	/**
	 * JSAPI 场景下的参数载荷
	 */
	private String jsApiParams;
	/**
	 * 展示给调用方的结果说明
	 */
	private String message;
	/**
	 * 是否为强制扣款
	 */
	private boolean forceDeduct;

	public static PayResult from(String payNo, ChannelResult result) {
		return from(payNo, result, false);
	}

	public static PayResult from(String payNo, ChannelResult result, boolean forceDeduct) {
		PayNextAction nextAction = PlatformNextActionResolver.resolvePayNextAction(
				result == null ? null : result.getStatus(),
				result == null ? null : result.getAction());
		return PayResult.builder()
				.payNo(payNo)
				.status(result == null ? null : result.getStatus())
				.nextAction(nextAction)
				.redirectUrl(result == null ? null : result.getRedirectUrl())
				.jsApiParams(result == null ? null : result.getJsApiParams())
				.message(resolveMessage(result == null ? null : result.getStatus(), nextAction,
						result == null ? null : result.getFailMsg()))
				.forceDeduct(forceDeduct)
				.build();
	}

	public static PayResult fromStored(String payNo, ChannelResult.Status status, PayNextAction nextAction,
	                                   Boolean forceDeduct, String failMsg) {
		return PayResult.builder()
				.payNo(payNo)
				.status(status)
				.nextAction(nextAction)
				.message(resolveMessage(status, nextAction, failMsg))
				.forceDeduct(Objects.equals(Boolean.TRUE, forceDeduct))
				.build();
	}

	private static String resolveMessage(ChannelResult.Status status, PayNextAction nextAction, String failMsg) {
		if (Objects.equals(ChannelResult.Status.SUCCESS, status)) {
			return "支付成功";
		}
		if (Objects.equals(ChannelResult.Status.FAILED, status)) {
			return ObjectUtils.defaultIfNull(failMsg, "支付失败");
		}
		switch (nextAction) {
			case INPUT_CODE:
				return "请输入短信验证码";
			case REDIRECT:
				return "请跳转至收银台完成支付";
			case OAUTH:
				return "请跳转至三方页面完成支付";
			case POLL:
			case NONE:
			default:
				return "支付处理中，请稍候";
		}
	}

}
