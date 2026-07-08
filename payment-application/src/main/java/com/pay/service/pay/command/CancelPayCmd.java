package com.pay.service.pay.command;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 取消支付命令，用于业务侧主动关闭未完成支付单。
 */
public class CancelPayCmd {
	/**
	 * 支付流水号
	 */
	private String payNo;
	/**
	 * 用户 ID，可选。
	 * 传入时会做归属校验。
	 */
	private Long userId;
	/**
	 * 取消原因
	 */
	private String reason;
	/**
	 * 宿主侧传入的操作人 ID
	 */
	private String operatorUserId;
	//额外参数
	private final Map<String, String> extra;
}