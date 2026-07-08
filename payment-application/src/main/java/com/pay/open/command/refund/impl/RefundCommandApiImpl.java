package com.pay.open.command.refund.impl;

import com.pay.open.command.refund.dto.request.ApiInitiateRefundRequest;
import com.pay.open.command.refund.dto.request.ApiQueryRefundtRequest;
import com.pay.open.command.refund.dto.response.ApiRefundOperationResponse;
import com.pay.domain.enums.type.OpType;
import com.pay.open.command.refund.RefundCommandApi;
import com.pay.service.callback.PlatformCallbackService;
import com.pay.service.refund.PlatformRefundService;
import com.pay.service.refund.command.InitiateRefundCmd;
import com.pay.service.refund.command.QueryRefundCmd;
import com.pay.service.refund.result.RefundResult;
import com.pay.util.RequestIpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static com.pay.util.PlatformValueUtils.requiredLong;
import static com.pay.util.PlatformValueUtils.requiredText;
import static com.pay.util.PlatformValueUtils.defaultIfBlank;

/**
 * 退款开放命令门面，负责退款请求与退款查询命令的参数归一化。
 */
@Service
@RequiredArgsConstructor
public class RefundCommandApiImpl implements RefundCommandApi {

    private final PlatformRefundService platformRefundService;
    private final PlatformCallbackService platformCallbackService;

    @Override
    public ApiRefundOperationResponse initiateRefund(ApiInitiateRefundRequest request) {
        // 退款命令只负责整理开放层入参，金额与可退校验由应用服务继续收口。
        RefundResult result = platformRefundService.initiateRefund(InitiateRefundCmd.builder()
                .payNo(requiredText(request.getPayNo(), "支付单号不能为空"))
                .refundAmount(requiredLong(request.getRefundAmount(), "退款金额不能为空"))
                .reason(defaultIfBlank(request.getReason(), "管理后台退款测试"))
                .operatorUserId(request.getOperatorUserId())
                .clientIp(RequestIpUtil.resolveClientIp(request.getClientIp()))
                .notifyUrl(defaultIfBlank(request.getNotifyUrl(), ""))
                .extra(request.getExtra())
                .build());
        ApiRefundOperationResponse response = new ApiRefundOperationResponse();
        response.setRefundNo(result.getRefundNo());
        response.setStatus(result.getStatus());
        response.setMessage(result.getMessage());
        return response;
    }

    @Override
    public ApiRefundOperationResponse queryRefund(ApiQueryRefundtRequest request) {
        // 查询保持最小必要参数，避免开放层重复拼装退款状态。
        RefundResult result = platformRefundService.queryRefund(QueryRefundCmd.builder()
                .refundNo(requiredText(request.getRefundNo(), "退款单号不能为空"))
                .userId(request.getUserId())
                .operatorUserId(request.getOperatorUserId())
                .extra(request.getExtra())
                .build());
        ApiRefundOperationResponse response = new ApiRefundOperationResponse();
        response.setRefundNo(result.getRefundNo());
        response.setStatus(result.getStatus());
        response.setMessage(result.getMessage());
        return response;
    }

    @Override
    public String handleCallback(String channelCode, String rawBody) {
        return platformCallbackService.handleCallback(
                requiredText(channelCode, "通道编码不能为空"),
                OpType.REFUND,
                requiredText(rawBody, "回调报文不能为空"));
    }
}
