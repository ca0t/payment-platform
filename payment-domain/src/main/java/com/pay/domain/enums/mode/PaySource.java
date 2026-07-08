package com.pay.domain.enums.mode;

/**
 * 支付发起来源。
 */
public enum PaySource {
	/**
	 * 用户主动支付。
	 */
	USER_ACTIVE_PAY("用户主动支付"),
	/**
	 * 人工手动代扣。
	 */
	MANUAL_DEDUCT("人工手动代扣"),
	/**
	 * 人工批量代扣。
	 */
	MANUAL_BATCH_DEDUCT("人工批量代扣"),
	/**
	 * 系统自动代扣。
	 */
	SYSTEM_AUTO_DEDUCT("系统自动代扣"),
;
	private final String desc;

	PaySource(String desc) {
		this.desc = desc;
	}

	public String getDesc() {
		return desc;
	}

	public static String defaultCode(boolean forceDeduct) {
		return forceDeduct ? MANUAL_DEDUCT.name() : USER_ACTIVE_PAY.name();
	}
}
