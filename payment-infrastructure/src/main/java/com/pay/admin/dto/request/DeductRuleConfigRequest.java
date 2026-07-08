package com.pay.admin.dto.request;

import lombok.Data;

@Data
public class DeductRuleConfigRequest {
    private String channelCode;
    private Integer dailyLimit;
    private Integer dailyFailLimit;
    private Integer monthlyLimit;
    private Integer monthlyFailLimit;
    private Boolean supportForceDeduct;
}
