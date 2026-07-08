package com.pay.domain.enums.type;

public enum ResultInboxSourceType {
	CALLBACK("回调"),
	COMPENSATION_QUERY("补偿查询");

	private final String desc;

	ResultInboxSourceType(String desc) {
		this.desc = desc;
	}

	public String getDesc() {
		return desc;
	}
}
