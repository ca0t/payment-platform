package com.pay.domain.enums.status;


/**
 * CardStatus
 *
 * @author wangyi.
 * @date 2026/4/25 12:37
 */

public enum CardStatus {
	ACTIVE("激活"),

	DISABLED("禁用");

	// 描述字段
	private final String desc;

	// 构造函数
	CardStatus(String desc) {
		this.desc = desc;
	}

	// Getter
	public String getDesc() {
		return desc;
	}
}
