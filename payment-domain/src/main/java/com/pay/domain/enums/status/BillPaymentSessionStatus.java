package com.pay.domain.enums.status;

public enum BillPaymentSessionStatus {
	PARTIAL("部分支付"),
	PAID("已支付"),
	CANCELLED("已关闭");

	private final String desc;

	BillPaymentSessionStatus(String desc) {
		this.desc = desc;
	}

	public String getDesc() {
		return desc;
	}
}
