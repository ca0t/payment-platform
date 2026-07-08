package com.pay.domain.enums.mode;

// ─────────────────────────────────────────────────────────────
// 结果获取方式（三种可并存，通道可同时支持多种）
// ─────────────────────────────────────────────────────────────
public enum ResultMode {
	/**
	 * 接口调用同步返回最终结果
	 */
	SYNC("同步通知"),
	/**
	 * 三方异步回调通知结果
	 */
	CALLBACK("异步通知"),
	/**
	 * 系统主动轮询查询结果
	 */
	QUERY("主动查询"),
	;
	// 描述字段
	private final String desc;

	// 构造函数
	ResultMode(String desc) {
		this.desc = desc;
	}

	// Getter
	public String getDesc() {
		return desc;
	}
}
