package com.pay.open.command.pay;

import com.pay.open.command.pay.dto.request.ApiConfirmPayRequest;
import com.pay.open.command.pay.dto.request.ApiCancelPayRequest;
import com.pay.open.command.pay.dto.request.ApiInitiatePayRequest;
import com.pay.open.command.pay.dto.request.ApiQueryPayRequest;
import com.pay.open.command.pay.dto.response.ApiPayOperationResponse;

public interface PayCommandApi {

    ApiPayOperationResponse initiatePay(ApiInitiatePayRequest request);

    ApiPayOperationResponse confirmPay(ApiConfirmPayRequest request);

    ApiPayOperationResponse cancelPay(ApiCancelPayRequest request);

    ApiPayOperationResponse queryPay(ApiQueryPayRequest request);

    /**
     * 处理支付通道回调，并返回通道要求的应答内容。
     */
    String handleCallback(String channelCode, String rawBody);
}
