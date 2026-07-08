package com.pay.domain.enums.status;

public enum PluginScanStatus {
	SUCCESS("成功"),
	PARTIAL("部分成功"),
	FAILED("失败"),
	DISABLED("已禁用");

	private final String desc;

	PluginScanStatus(String desc) {
		this.desc = desc;
	}

	public String getDesc() {
		return desc;
	}
}
