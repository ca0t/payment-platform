package com.pay.service.pay.command;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 支付结果查询命令，用于业务侧主动刷新支付状态。
 */
public class QueryPayCmd {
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
	 * 宿主侧传入的操作人 ID
	 */
	private String operatorUserId;
	//额外参数
	private final Map<String, String> extra;
}