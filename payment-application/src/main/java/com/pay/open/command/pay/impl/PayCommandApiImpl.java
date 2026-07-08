package com.pay.open.command.pay.impl;

import com.pay.open.command.pay.PayCommandApi;
import com.pay.open.command.pay.dto.request.ApiCancelPayRequest;
import com.pay.open.command.pay.dto.request.ApiConfirmPayRequest;
import com.pay.open.command.pay.dto.request.ApiInitiatePayRequest;
import com.pay.open.command.pay.dto.request.ApiQueryPayRequest;
import com.pay.open.command.pay.dto.response.ApiPayOperationResponse;
import com.pay.domain.enums.type.OpType;
import com.pay.exception.PaymentException;
import com.pay.service.callback.PlatformCallbackService;
import com.pay.service.pay.PlatformPaymentService;
import com.pay.service.pay.command.CancelPayCmd;
import com.pay.service.pay.command.ConfirmPayCmd;
import com.pay.service.pay.command.InitiatePayCmd;
import com.pay.service.pay.command.QueryPayCmd;
import com.pay.service.pay.result.PayResult;
import com.pay.util.RequestIpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

import static com.pay.util.PlatformValueUtils.requiredLong;
import static com.pay.util.PlatformValueUtils.requiredText;
import static com.pay.util.PlatformValueUtils.trimToNull;
import static com.pay.util.PlatformValueUtils.defaultIfBlank;

/**
 * 支付开放命令门面，负责请求校验、参数归一化与应用服务编排。
 */
@Service
@RequiredArgsConstructor
public class PayCommandApiImpl implements PayCommandApi {

    private final PlatformPaymentService platformPaymentService;
    private final PlatformCallbackService platformCallbackService;

    @Override
    public ApiPayOperationResponse initiatePay(ApiInitiatePayRequest request) {
        // 发起支付前先做基础参数校验，避免无效请求进入支付主流程。
        validateInitiatePayRequest(request);
        PayResult result = platformPaymentService.initiatePay(InitiatePayCmd.builder()
                .bizOrderNo(requiredText(request.getBizOrderNo(), "业务订单号不能为空"))
                .bizBillNo(requiredText(request.getBizBillNo(), "业务账单号不能为空"))
                .bizPayNo(trimToNull(request.getBizPayNo()))
                .billType(trimToNull(request.getBillType()))
                .totalBillAmount(Objects.isNull(request.getTotalBillAmount()) ? request.getAmount() : request.getTotalBillAmount())
                .amount(requiredLong(request.getAmount(), "支付金额不能为空"))
                .channelCode(trimToNull(request.getChannelCode()))
                .payMode(request.getPayMode())
                .paySource(request.getPaySource())
                .userCardId(request.getUserCardId())
                .userId(requiredLong(request.getUserId(), "用户ID不能为空"))
                .notifyUrl(defaultIfBlank(request.getNotifyUrl(), ""))
                .subject(defaultIfBlank(request.getSubject(), request.getBizOrderNo()))
                .wechatEnv(Objects.equals(Boolean.TRUE, request.getWechatEnv()))
                .alipayEnv(Objects.equals(Boolean.TRUE, request.getAlipayEnv()))
                .quickPayEnabled(Objects.equals(Boolean.TRUE, request.getQuickPayEnabled()))
                .forceDeduct(Objects.equals(Boolean.TRUE, request.getForceDeduct()))
                .operatorUserId(trimToNull(request.getOperatorUserId()))
                .remark(trimToNull(request.getRemark()))
                .clientIp(RequestIpUtil.resolveClientIp(request.getClientIp()))
                .extra(request.getExtra())
                .build());
        return toPayOperationResponse(result);
    }

    @Override
    public ApiPayOperationResponse confirmPay(ApiConfirmPayRequest request) {
        // 确认支付仅补齐短信验证码等交互字段，不改动原支付单核心要素。
        PayResult result = platformPaymentService.confirmPay(ConfirmPayCmd.builder()
                .payNo(requiredText(request.getPayNo(), "支付单号不能为空"))
                .smsCode(requiredText(request.getSmsCode(), "短信验证码不能为空"))
                .userId(requiredLong(request.getUserId(), "用户ID不能为空"))
                .operatorUserId(request.getOperatorUserId())
                .extra(request.getExtra())
                .build());
        return toPayOperationResponse(result);
    }

    @Override
    public ApiPayOperationResponse cancelPay(ApiCancelPayRequest request) {
        PayResult result = platformPaymentService.cancelPay(CancelPayCmd.builder()
                .payNo(requiredText(request.getPayNo(), "支付单号不能为空"))
                .userId(requiredLong(request.getUserId(), "用户id不能为空"))
                .reason(defaultIfBlank(request.getReason(), "业务取消支付"))
                .operatorUserId(request.getOperatorUserId())
                .extra(request.getExtra())
                .build());
        return toPayOperationResponse(result);
    }

    @Override
    public ApiPayOperationResponse queryPay(ApiQueryPayRequest request) {
        PayResult result = platformPaymentService.queryPay(QueryPayCmd.builder()
                .payNo(requiredText(request.getPayNo(), "支付单号不能为空"))
                .userId(requiredLong(request.getUserId(), "用户ID不能为空"))
                .operatorUserId(request.getOperatorUserId())
                .extra(request.getExtra())
                .build());
        return toPayOperationResponse(result);
    }

    @Override
    public String handleCallback(String channelCode, String rawBody) {
        return platformCallbackService.handleCallback(
                requiredText(channelCode, "通道编码不能为空"),
                OpType.PAY,
                requiredText(rawBody, "回调报文不能为空"));
    }

    private ApiPayOperationResponse toPayOperationResponse(PayResult result) {
        ApiPayOperationResponse response = new ApiPayOperationResponse();
        response.setPayNo(result.getPayNo());
        response.setStatus(result.getStatus() == null ? null : result.getStatus());
        response.setNextAction(result.getNextAction() == null ? null : result.getNextAction());
        response.setRedirectUrl(result.getRedirectUrl());
        response.setJsApiParams(result.getJsApiParams());
        response.setMessage(result.getMessage());
        response.setForceDeduct(result.isForceDeduct());
        return response;
    }

    private void validateInitiatePayRequest(ApiInitiatePayRequest request) {
        if (request == null) {
            throw new PaymentException("INVALID_PARAM", "支付请求不能为空");
        }
        if (request.getAmount() == null) {
            throw new PaymentException("INVALID_PARAM", "支付金额不能为空");
        }
        if (request.getAmount() <= 0) {
            throw new PaymentException("PAY_AMOUNT_ERROR", "支付金额不能小于0");
        }
        String channelCode = trimToNull(request.getChannelCode());
        String billType = trimToNull(request.getBillType());
        // 强制扣款场景必须显式指定通道，避免路由结果与业务预期不一致。
        if (Objects.equals(Boolean.TRUE, request.getForceDeduct()) && channelCode == null) {
            throw new PaymentException("INVALID_PARAM", "强制扣款必须指定 channelCode");
        }
        if (channelCode == null && billType == null) {
            throw new PaymentException("MISSING_CHANNEL", "必须提供 channelCode 或 billType 参数");
        }
    }
}
