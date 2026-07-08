package com.pay.service.pay.command;

/**
 * 支付场景补充参数。
 */
@lombok.Data
@lombok.Builder
public class PaySceneParams {
	/**
	 * 收银台跳转地址
	 */
	private String redirectUrl;
	/**
	 * 微信 JSAPI 等前端拉起支付参数
	 */
	private String jsApiParams;
}
