package com.pay.open.command.refund.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 支付结果查询请求。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiQueryRefundtRequest {
    /**
     * 支付流水号。
     */
    private String refundNo;
    /**
     * 用户 ID，可选；传入时中台会尽量校验支付单归属。
     */
    private Long userId;
    /**
     * 宿主侧传入的操作人 ID。
     */
    private String operatorUserId;
    //额外参数
    private Map<String, String> extra;
}
