package com.pay.domain.enums.mode;

// ─────────────────────────────────────────────────────────────
// 支付模式枚举（对应需求文档：五种支付模式）
// ─────────────────────────────────────────────────────────────
public enum PayMode {
	/**
	 * 模式一：强制短信验证码，用户输入后扣款
	 */
	SMS_PAY("短信支付"),
	/**
	 * 模式二：无感直接扣款，无需用户参与
	 */
	DIRECT_PAY("免短支付"),
	/**
	 * 模式三：返回支付宝收银台链接，前端拉起
	 */
	ALIPAY_REDIRECT("支付宝收银台"),
	/**
	 * 模式四：返回微信支付参数，前端拉起微信收银台
	 */
	WECHAT_PAY("微信收银台"),
;
	// 描述字段
	private final String desc;

	// 构造函数
	PayMode(String desc) {
		this.desc = desc;
	}

	// Getter
	public String getDesc() {
		return desc;
	}
}
