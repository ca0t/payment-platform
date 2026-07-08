package com.pay.domain.enums.type;

/**
 * 操作类型枚举。
 * 贯穿整个系统：Adapter 接口、ResultProcessor、补偿调度器均使用此枚举
 */
public enum OpType {
	/**
	 * 支付（扣款）
	 */
	PAY("支付"),
	/**
	 * 绑卡
	 */
	BIND("绑卡"),
	/**
	 * 代付（打款到用户卡）
	 */
	PAYOUT("代付"),
	/**
	 * 退款
	 */
	REFUND("退款"),
	;
	// 描述字段
	private final String desc;

	// 构造函数
	OpType(String desc) {
		this.desc = desc;
	}

	// Getter
	public String getDesc() {
		return desc;
	}
}
