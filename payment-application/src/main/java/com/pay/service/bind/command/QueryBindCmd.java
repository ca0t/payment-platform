package com.pay.service.bind.command;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 主动查询绑卡结果命令。
 */
public class QueryBindCmd {
	/**
	 * 绑卡订单号
	 */
	private String bindOrderNo;
	/**
	 * 用户 ID，用于做归属校验
	 */
	private Long userId;
	/**
	 * 宿主侧传入的操作人 ID
	 */
	private String operatorUserId;
	//额外参数
	private final Map<String, String> extra;
}