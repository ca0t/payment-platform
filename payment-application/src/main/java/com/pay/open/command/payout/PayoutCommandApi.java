package com.pay.open.command.payout;

import com.pay.open.command.payout.dto.request.ApiInitiatePayoutRequest;
import com.pay.open.command.payout.dto.request.ApiQueryPayoutRequest;
import com.pay.open.command.payout.dto.response.ApiPayoutOperationResponse;

public interface PayoutCommandApi {

    ApiPayoutOperationResponse initiatePayout(ApiInitiatePayoutRequest request);

    ApiPayoutOperationResponse queryPayout(ApiQueryPayoutRequest request);

    /**
     * 处理代付通道回调，并返回通道要求的应答内容。
     */
    String handleCallback(String channelCode, String rawBody);
}
