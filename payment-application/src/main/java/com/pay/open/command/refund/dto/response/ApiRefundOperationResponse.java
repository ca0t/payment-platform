package com.pay.open.command.refund.dto.response;

import com.pay.channel.ChannelResult;
import lombok.Data;

/**
 * 退款操作响应。
 */
@Data
public class ApiRefundOperationResponse {
    /**
     * 退款单号。
     */
    private String refundNo;
    /**
     * 当前退款状态。
     */
    private ChannelResult.Status status;
    /**
     * 展示给调用方的结果说明。
     */
    private String message;
}
