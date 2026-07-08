package com.pay.service.refund.command;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 主动查询退款结果命令。
 */
public class QueryRefundCmd {
	/**
	 * 退款单号
	 */
	private String refundNo;
	/**
	 * 用户 ID，可选；传入时校验退款关联支付单归属
	 */
	private Long userId;
	/**
	 * 后台操作人用户 ID
	 */
	private String operatorUserId;
	//额外参数
	private final Map<String, String> extra;
}
