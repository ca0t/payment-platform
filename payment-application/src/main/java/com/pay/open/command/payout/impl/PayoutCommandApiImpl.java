package com.pay.open.command.payout.impl;

import com.pay.open.command.payout.PayoutCommandApi;
import com.pay.open.command.payout.dto.request.ApiInitiatePayoutRequest;
import com.pay.open.command.payout.dto.request.ApiQueryPayoutRequest;
import com.pay.open.command.payout.dto.response.ApiPayoutOperationResponse;
import com.pay.domain.enums.type.OpType;
import com.pay.service.callback.PlatformCallbackService;
import com.pay.service.payout.PlatformPayoutService;
import com.pay.service.payout.command.InitiatePayoutCmd;
import com.pay.service.payout.command.QueryPayoutCmd;
import com.pay.service.payout.result.PayoutResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;


import static com.pay.util.PlatformValueUtils.requiredLong;
import static com.pay.util.PlatformValueUtils.requiredText;
import static com.pay.util.PlatformValueUtils.trimToNull;

/**
 * 代付开放命令门面，统一处理代付请求和查询请求的入参转换。
 */
@Service
@RequiredArgsConstructor
public class PayoutCommandApiImpl implements PayoutCommandApi {

    private final PlatformPayoutService platformPayoutService;
    private final PlatformCallbackService platformCallbackService;

    @Override
    public ApiPayoutOperationResponse initiatePayout(ApiInitiatePayoutRequest request) {
        // 代付发起阶段统一清洗业务单号和通道参数，避免下游重复做开放层兼容处理。
        PayoutResult result = platformPayoutService.initiatePayout(InitiatePayoutCmd.builder()
                .bizOrderNo(requiredText(request.getBizOrderNo(), "业务订单号不能为空"))
                .channelCode(trimToNull(request.getChannelCode()))
                .userId(requiredLong(request.getUserId(), "用户ID不能为空"))
                .idCardNo(request.getIdCardNo())
                .amount(requiredLong(request.getAmount(), "代付金额不能为空"))
                .bankCardId(request.getUserCardId())
                .mobile(request.getMobile())
                .operatorUserId(request.getOperatorUserId())
                .clientIp(request.getClientIp())
                .notifyUrl(trimToNull(request.getNotifyUrl()))
                .extra(request.getExtra())
                .build());
        return toPayoutOperationResponse(result);
    }

    @Override
    public ApiPayoutOperationResponse queryPayout(ApiQueryPayoutRequest request) {
        // 查询沿用原始用户上下文，便于应用层继续做权限与幂等校验。
        PayoutResult result = platformPayoutService.queryPayout(QueryPayoutCmd.builder()
                .payoutNo(requiredText(request.getPayoutNo(), "代付单号不能为空"))
                .userId(request.getUserId())
                .operatorUserId(request.getOperatorUserId())
                .clientIp(request.getClientIp())
                .extra(request.getExtra())
                .build());
        return toPayoutOperationResponse(result);
    }

    @Override
    public String handleCallback(String channelCode, String rawBody) {
        return platformCallbackService.handleCallback(
                requiredText(channelCode, "通道编码不能为空"),
                OpType.PAYOUT,
                requiredText(rawBody, "回调报文不能为空"));
    }

    private ApiPayoutOperationResponse toPayoutOperationResponse(PayoutResult result) {
        // 统一回传当前通道执行结果，避免调用方拼接多份状态字段。
        ApiPayoutOperationResponse response = new ApiPayoutOperationResponse();
        response.setCode(result.getCode());
        response.setPayoutNo(result.getPayoutNo());
        response.setBizOrderNo(result.getBizOrderNo());
        response.setStatus(result.getStatus());
        response.setNextAction(result.getNextAction());
        response.setChannelCode(result.getCurrentChannelCode());
        response.setChannelTraceNo(result.getChannelTraceNo());
        response.setMessage(result.getMessage());
        return response;
    }
}
