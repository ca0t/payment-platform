package com.pay.service.pay.command;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 确认支付命令，用于提交短信验证码完成支付。
 */
public class ConfirmPayCmd {
	/**
	 * 支付流水号
	 */
	private String payNo;
	/**
	 * 短信验证码
	 */
	private String smsCode;
	/**
	 * 用户 ID
	 */
	private Long userId;
	/**
	 * 宿主侧传入的操作人 ID
	 */
	private String operatorUserId;
	//额外参数
	private final Map<String, String> extra;
}