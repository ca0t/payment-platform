package com.pay.open.command.pay.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 确认支付请求。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiConfirmPayRequest {
    /**
     * 支付流水号。
     */
    private String payNo;
    /**
     * 短信验证码。
     */
    private String smsCode;
    /**
     * 用户 ID。
     */
    private Long userId;
    /**
     * 宿主侧传入的操作人 ID。
     */
    private String operatorUserId;
    //额外参数
    private Map<String, String> extra;
}
