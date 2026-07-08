package com.pay.domain.enums.status;

public enum ChannelAdapterStatus {
	LOADED("已加载"),
	MISSING("缺失"),
	UNLOADED("已卸载"),
	MANUAL("手动维护");

	private final String desc;

	ChannelAdapterStatus(String desc) {
		this.desc = desc;
	}

	public String getDesc() {
		return desc;
	}
}
