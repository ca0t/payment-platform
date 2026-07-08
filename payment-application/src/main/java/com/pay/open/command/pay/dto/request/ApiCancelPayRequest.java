package com.pay.open.command.pay.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 取消支付请求。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiCancelPayRequest {
    /**
     * 支付流水号。
     */
    private String payNo;
    /**
     * 用户 ID。
     * 作为业务侧归属校验使用。
     */
    private Long userId;
    /**
     * 取消原因。
     */
    private String reason;
    /**
     * 宿主侧传入的操作人 ID。
     */
    private String operatorUserId;
    //额外参数
    private Map<String, String> extra;
}
