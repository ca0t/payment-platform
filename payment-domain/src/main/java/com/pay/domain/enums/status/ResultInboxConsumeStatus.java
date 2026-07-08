package com.pay.domain.enums.status;

public enum ResultInboxConsumeStatus {
	NEW("待消费"),
	PROCESSING("处理中"),
	RETRY("待重试"),
	DONE("已完成"),
	DEAD("已死亡");

	private final String desc;

	ResultInboxConsumeStatus(String desc) {
		this.desc = desc;
	}

	public String getDesc() {
		return desc;
	}
}
