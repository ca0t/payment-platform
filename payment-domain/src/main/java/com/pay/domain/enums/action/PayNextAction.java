package com.pay.domain.enums.action;

/**
 * 支付流程中，前端下一步应执行的操作语义。
 */
public enum PayNextAction {

	/** 无需额外动作，流程已结束。 */
	NONE,

	/** 等待回调或轮询查询。 */
	POLL,

	/** 输入短信验证码后继续支付。 */
	INPUT_CODE,

	/** 跳转收银台或三方页面。 */
	REDIRECT,

	/** 跳转授权页面。 */
	OAUTH
}
