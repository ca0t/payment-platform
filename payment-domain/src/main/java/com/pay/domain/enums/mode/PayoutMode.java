package com.pay.domain.enums.mode;

/**
 * 代付模式枚举。
 */
public enum PayoutMode {

    /**
     * 银行卡出款
     */
    BANK_CARD("银行卡代付"),

    /**
     * 钱包出款
     */
    WALLET("钱包代付"),

    /**
     * 实时到账
     */
    REALTIME("实时到账");

    private final String desc;

    PayoutMode(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }
}
