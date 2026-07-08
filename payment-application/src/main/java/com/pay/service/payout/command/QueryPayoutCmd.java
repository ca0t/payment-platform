package com.pay.service.payout.command;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 主动查询代付结果命令。
 */
public class QueryPayoutCmd {
	/**
	 * 代付单号
	 */
	private String payoutNo;
	/**
	 * 用户 ID，可选；传入时校验代付单归属
	 */
	private Long userId;
	/**
	 * 后台操作人用户 ID
	 */
	private String operatorUserId;
	/** 用户ip */
	private final String clientIp;
	//额外参数
	private final Map<String, String> extra;
}
