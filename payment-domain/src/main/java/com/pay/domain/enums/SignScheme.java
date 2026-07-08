package com.pay.domain.enums;

public enum SignScheme {
    RSA("RSA签名"),
    SM2("SM2国密"),
    MD5("MD5签名"),
    CERT_SSL("证书签名"),
    HMAC_SHA256("HMAC-SHA256");

    private final String desc;

    SignScheme(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }
}
