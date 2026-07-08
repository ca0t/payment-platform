package com.pay.domain.enums.mode;

// ─────────────────────────────────────────────────────────────
// 绑卡模式枚举（对应需求文档：模式A / B + 微信/支付宝授权）
// ─────────────────────────────────────────────────────────────
public enum BindMode {
	/**
	 * 模式A：跳转三方 H5 页面完成绑卡，结果通过回调/查询获取
	 */
	REDIRECT_H5("跳转三方页面"),
	/**
	 * 模式B：系统调通道接口发短信，用户输入验证码完成授权
	 */
	SMS_VERIFY("短信验证"),
	/**
	 * 微信原生：OAuth 授权，获取用户 openid
	 */
	OAUTH_WECHAT(" 微信授权"),
	/**
	 * 支付宝原生：OAuth 授权，获取用户 uid
	 */
	OAUTH_ALIPAY("支付宝授权"),
	/**
	 * 无需绑卡，直接支付
	 */
	NONE("无需绑卡"),

	;

	// 描述字段
	private final String desc;

	// 构造函数
	BindMode(String desc) {
		this.desc = desc;
	}

	// Getter
	public String getDesc() {
		return desc;
	}
}
