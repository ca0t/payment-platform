package com.pay.service.refund.command;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 发起退款命令。
 */
public class InitiateRefundCmd {
	/**
	 * 原支付流水号
	 */
	private String payNo;
	/**
	 * 退款金额（分）
	 */
	private Long refundAmount;
	/**
	 * 退款原因
	 */
	private String reason;
	/**
	 * 后台操作人用户 ID
	 */
	private String operatorUserId;
	/** 用户ip */
	private String clientIp;
	/** 异步通知地址 */
	private String notifyUrl;
	//额外参数
	private final Map<String, String> extra;
}