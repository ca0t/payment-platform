package com.pay.open.command.refund;

import com.pay.open.command.refund.dto.request.ApiInitiateRefundRequest;
import com.pay.open.command.refund.dto.request.ApiQueryRefundtRequest;
import com.pay.open.command.refund.dto.response.ApiRefundOperationResponse;

public interface RefundCommandApi {

    ApiRefundOperationResponse initiateRefund(ApiInitiateRefundRequest request);

    ApiRefundOperationResponse queryRefund(ApiQueryRefundtRequest request);

    /**
     * 处理退款通道回调，并返回通道要求的应答内容。
     */
    String handleCallback(String channelCode, String rawBody);
}
