package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DeductRuleConfigResponse {
    private String channelCode;
    private Integer dailyLimit;
    private Integer dailyFailLimit;
    private Integer monthlyLimit;
    private Integer monthlyFailLimit;
    private Boolean supportForceDeduct;
    private String updatedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
