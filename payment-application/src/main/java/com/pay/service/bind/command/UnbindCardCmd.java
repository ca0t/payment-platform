package com.pay.service.bind.command;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 解绑卡命令。
 */
public class UnbindCardCmd {
	/**
	 * 用户 ID
	 */
	private Long userId;
	/**
	 * 用户卡记录 ID
	 */
	private Long userCardId;
	/**
	 * 宿主侧传入的操作人 ID
	 */
	private String operatorUserId;
	//额外参数
	private Map<String, String> extra;
}