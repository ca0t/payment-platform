package com.pay.domain.enums.mode;

/**
 * 退款模式枚举。
 */
public enum RefundMode {

    /**
     * 原路退回
     */
    ORIGINAL_ROUTE("原路退款"),

    /**
     * 余额退回
     */
    BALANCE("退回余额"),

    /**
     * 人工退款
     */
    MANUAL("人工退款");

    private final String desc;

    RefundMode(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }
}
