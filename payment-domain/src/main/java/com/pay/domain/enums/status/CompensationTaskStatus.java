package com.pay.domain.enums.status;

public enum CompensationTaskStatus {
	PENDING("待补偿"),
	DONE("已完成"),
	EXHAUSTED("已耗尽");

	private final String desc;

	CompensationTaskStatus(String desc) {
		this.desc = desc;
	}

	public String getDesc() {
		return desc;
	}
}
