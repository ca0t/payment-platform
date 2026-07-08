package com.pay.service.payout.command;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 发起代付命令。
 */
public class InitiatePayoutCmd {
	/**
	 * 业务订单号
	 */
	private String bizOrderNo;
	/**
	 * 通道编码
	 */
	private String channelCode;
	/**
	 * 用户 ID
	 */
	private Long userId;
	/**
	 * 代付金额（分）
	 */
	private Long amount;
	/**
	 * 银行卡Id
	 */
	private Long bankCardId;
	/**
	 * 后台操作人用户 ID
	 */
	private String operatorUserId;
	/**
	 * 收款人证件号
	 */
	private String idCardNo;
	/** 银行预留手机号 */
	private String mobile;
	/** 用户ip */
	private String clientIp;
	/** 异步通知地址 */
	private String notifyUrl;
	//额外参数
	private final Map<String, String> extra;
}
