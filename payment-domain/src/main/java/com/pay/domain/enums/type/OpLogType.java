package com.pay.domain.enums.type;


/**
 * 操作日志类型枚举
 */

public enum OpLogType {
	/**
	 * 绑卡前银行卡支持验证（业务方入参 → 验证结果）
	 */
	BIND_VERIFY("绑卡验证"),

	/**
	 * 发起绑卡（业务方入参 → 三方请求/响应）
	 */
	BIND_INIT("发起绑卡"),

	/**
	 * 确认绑卡-输入验证码（入参 → 三方请求/响应）
	 */
	BIND_CONFIRM("确认绑卡"),

	/**
	 * 查询绑卡结果（补偿调度）
	 */
	BIND_QUERY("查询绑卡"),

	/**
	 * 解绑银行卡
	 */
	BIND_UNBIND("解绑银行卡"),

	/**
	 * 三方绑卡回调（三方推送 → 处理结果）
	 */
	BIND_CALLBACK("绑卡回调"),

	/**
	 * 发起支付
	 */
	PAY_INIT("发起支付"),

	/**
	 * 确认支付-输入验证码
	 */
	PAY_CONFIRM("确认支付"),

	/**
	 * 查询支付结果（补偿调度）
	 */
	PAY_QUERY("查询支付"),

	/**
	 * 取消支付
	 */
	PAY_CANCEL("取消支付"),

	/**
	 * 三方支付回调
	 */
	PAY_CALLBACK("支付回调"),

	/**
	 * 发起退款
	 */
	REFUND_INIT("发起退款"),

	/**
	 * 查询退款结果
	 */
	REFUND_QUERY("查询退款"),

	/**
	 * 三方退款回调
	 */
	REFUND_CALLBACK("退款回调"),

	/**
	 * 发起代付
	 */
	PAYOUT_INIT("发起代付"),

	/**
	 * 查询代付结果
	 */
	PAYOUT_QUERY("查询代付"),

	/**
	 * 三方代付回调
	 */
	PAYOUT_CALLBACK("代付回调"),

	/**
	 * 商户信息查询
	 */
	MERCHANT_INFO_QUERY("商户信息查询"),

	/**
	 * 商户余额查询
	 */
	MERCHANT_BALANCE_QUERY("商户余额查询"),

	/**
	 * 商户充值
	 */
	MERCHANT_RECHARGE_INIT("商户充值"),

	/**
	 * 商户充值查询
	 */
	MERCHANT_RECHARGE_QUERY("商户充值查询"),

	/**
	 * 商户转账
	 */
	MERCHANT_TRANSFER_INIT("商户转账"),

	/**
	 * 商户转账查询
	 */
	MERCHANT_TRANSFER_QUERY("商户转账查询"),

	/**
	 * 商户提现
	 */
	MERCHANT_WITHDRAW_INIT("商户提现"),

	/**
	 * 商户提现查询
	 */
	MERCHANT_WITHDRAW_QUERY("商户提现查询"),

	/**
	 * 商户注册
	 */
	MERCHANT_REGISTER_INIT("商户注册"),

	/**
	 * 商户注册查询
	 */
	MERCHANT_REGISTER_QUERY("商户注册查询"),

	/**
	 * 系统配置
	 */
	SYSTEM_CONFIG_INIT("系统配置"),

	/**
	 * 系统配置查询
	 */
	SYSTEM_CONFIG_QUERY("系统配置查询"),
	;

	// 描述字段
	private final String desc;

	// 构造函数
	OpLogType(String desc) {
		this.desc = desc;
	}

	// Getter
	public String getDesc() {
		return desc;
	}

}
