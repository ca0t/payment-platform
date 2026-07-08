package com.pay.domain.enums.type;

public enum ChannelAdapterSourceType {
	RUNTIME("运行时"),
	PLUGIN("插件"),
	MANUAL("手动");

	private final String desc;

	ChannelAdapterSourceType(String desc) {
		this.desc = desc;
	}

	public String getDesc() {
		return desc;
	}
}
