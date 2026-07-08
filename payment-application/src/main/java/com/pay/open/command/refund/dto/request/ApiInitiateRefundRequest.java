package com.pay.open.command.refund.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 发起退款请求。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiInitiateRefundRequest {
    /**
     * 原支付流水号。
     */
    private String payNo;
    /**
     * 退款金额，单位分。
     */
    private Long refundAmount;
    /**
     * 退款原因。
     */
    private String reason;
    /**
     * 后台操作人用户 ID。
     */
    private String operatorUserId;
    /** 用户ip */
    private String clientIp;
    /** 异步通知地址 */
    private String notifyUrl;
    //额外参数
    private Map<String, String> extra;
}
