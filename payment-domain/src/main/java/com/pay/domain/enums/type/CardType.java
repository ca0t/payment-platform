package com.pay.domain.enums.type;

public enum CardType {
	DEBIT("借记卡"),
	CREDIT("信用卡");

	private final String desc;

	CardType(String desc) {
		this.desc = desc;
	}

	public String getDesc() {
		return desc;
	}
}
