package com.pay.domain.enums.mode;


/**
 * 操作日志模式枚举
 * <p>
 * 1. 业务方主动调用；
 * 2. 三方异步回调；
 * 3. 补偿调度主动查询；
 * 4. 管理后台人工操作。
 * 5. 待定。
 */

public enum OpLogSourceMode {
	/**
	 * 业务方主动调用
	 */
	BUSINESS("业务方主动调用"),
	/**
	 * 三方异步回调
	 */
	CHANNEL("异步回调"),
	/**
	 * 补偿调度主动查询
	 */
	SCHEDULER("补偿调度"),
	/**
	 * 管理后台人工操作
	 */
	ADMIN("管理后台人工操作"),
	/**
	 * 待定
	 */
	OTHER("其他")

	;

	// 描述字段
	private final String desc;

	// 构造函数
	OpLogSourceMode(String desc) {
		this.desc = desc;
	}

	// Getter
	public String getDesc() {
		return desc;
	}
}
