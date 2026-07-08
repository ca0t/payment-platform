package com.pay.open.command.bind.impl;

import com.pay.open.command.bind.BindCommandApi;
import com.pay.open.command.bind.dto.request.ApiConfirmBindRequest;
import com.pay.open.command.bind.dto.request.ApiCreateBindGroupRequest;
import com.pay.open.command.bind.dto.request.ApiInitiateBindRequest;
import com.pay.open.command.bind.dto.request.ApiQueryBindGroupRequest;
import com.pay.open.command.bind.dto.request.ApiQueryBindRequest;
import com.pay.open.command.bind.dto.request.ApiUnbindCardRequest;
import com.pay.open.command.bind.dto.response.ApiBindBankCardInfoResponse;
import com.pay.open.command.bind.dto.response.ApiBindOperationResponse;
import com.pay.open.command.bind.dto.response.ApiUnbindCardResponse;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.type.OpType;
import com.pay.exception.PaymentException;
import com.pay.service.callback.PlatformCallbackService;
import com.pay.service.bind.PlatformBindService;
import com.pay.service.bind.command.ConfirmBindCmd;
import com.pay.service.bind.command.CreateBindGroupCmd;
import com.pay.service.bind.command.InitiateBindCmd;
import com.pay.service.bind.command.QueryBindCmd;
import com.pay.service.bind.command.UnbindCardCmd;
import com.pay.service.bind.result.BindResult;
import com.pay.service.bind.result.UnbindResult;
import com.pay.util.RequestIpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;


import static com.pay.util.PlatformValueUtils.requiredLong;
import static com.pay.util.PlatformValueUtils.requiredText;
import static com.pay.util.PlatformValueUtils.trimToNull;
import static com.pay.util.PlatformValueUtils.defaultIfBlank;
import static com.pay.util.PlatformValueUtils.isNotEmpty;
import static com.pay.util.PlatformValueUtils.requiredObject;

/**
 * 绑卡开放命令门面，负责将开放接口请求转换为绑卡应用层命令。
 */
@Service
@RequiredArgsConstructor
public class BindCommandApiImpl implements BindCommandApi {

    private final PlatformBindService platformBindService;
    private final PlatformCallbackService platformCallbackService;

    @Override
    public ApiBindOperationResponse createBindGroup(ApiCreateBindGroupRequest request) {
        // 创建绑卡组时固化用户本次绑卡所需的身份与卡要素，供后续通道路由复用。
        BindResult result = platformBindService.createBindGroup(
                CreateBindGroupCmd.builder()
                        .userId(requiredLong(request.getUserId(), "用户ID不能为空"))
                        .bankCardNo(requiredText(request.getBankCardNo(), "银行卡号不能为空"))
                        .bankName(requiredText(request.getBankName(), "开户行不能为空"))
                        .bankBranchName(request.getBankBranchName())
                        .bankShortName(trimToNull(request.getBankShortName()))
                        .bankCodeSnapshot(trimToNull(request.getBankCodeSnapshot()))
                        .mobile(requiredText(request.getMobile(), "手机号不能为空"))
                        .userName(requiredText(request.getUserName(), "持卡人不能为空"))
                        .idCardNo(requiredText(request.getIdCardNo(), "身份证号不能为空"))
                        .cardType(defaultIfBlank(request.getCardType(), "DEBIT"))
                        .changeGroupNo(trimToNull(request.getChangeGroupNo()))
                        .build());
        return toBindOperationResponse(result);
    }

    @Override
    public ApiBindOperationResponse initiateBind(ApiInitiateBindRequest request) {
        // 发起绑卡时优先使用本次请求中的通道与银行编码快照，避免受历史缓存影响。
        BindResult result = platformBindService.initiateBind(InitiateBindCmd.builder()
                .userId(requiredLong(request.getUserId(), "用户ID不能为空"))
                .groupNo(trimToNull(request.getGroupNo()))
                .channelCode(requiredText(request.getChannelCode(), "绑卡通道不能为空"))
                .bindMode(parseBindMode(request.getBindMode()))
                .bankCardNo(requiredText(request.getBankCardNo(), "银行卡号不能为空"))
                .bankName(defaultIfBlank(request.getBankName(), ""))
                .bankBranchName(request.getBankBranchName())
                .bankShortName(trimToNull(request.getBankShortName()))
                .bankCnaps(trimToNull(request.getBankCnaps()))
                .mobile(requiredText(request.getMobile(), "手机号不能为空"))
                .userName(requiredText(request.getUserName(), "持卡人不能为空"))
                .idCardNo(requiredText(request.getIdCardNo(), "身份证号不能为空"))
                .bankCardCodes(mergeBankCardCodes(request))
                .cardType(defaultIfBlank(request.getCardType(), "DEBIT"))
                .operatorUserId(request.getOperatorUserId())
                .notifyUrl(defaultIfBlank(request.getNotifyUrl(), ""))
                .returnUrl(defaultIfBlank(request.getReturnUrl(), ""))
                .clientIp(requiredText(RequestIpUtil.resolveClientIp(request.getClientIp()), "请求ip不能为空"))
                .extra(request.getExtra())
                .build());
        return toBindOperationResponse(result);
    }

    @Override
    public ApiBindOperationResponse confirmBind(ApiConfirmBindRequest request) {
        // 确认绑卡阶段仅补充验证码和卡片敏感校验信息。
        BindResult result = platformBindService.confirmBind(ConfirmBindCmd.builder()
                .bindOrderNo(requiredText(request.getBindOrderNo(), "绑卡订单号不能为空"))
                .smsCode(trimToNull(request.getSmsCode()))
                .amount(trimToNull(request.getAmount()))
                .verifyWay(trimToNull(request.getVerifyWay()))
                .cvn2(trimToNull(request.getCvn2()))
                .validDate(trimToNull(request.getValidDate()))
                .operatorUserId(request.getOperatorUserId())
                .clientIp(RequestIpUtil.resolveClientIp(request.getClientIp()))
                .extra(request.getExtra())
                .build());
        return toBindOperationResponse(result);
    }

    @Override
    public ApiBindOperationResponse queryBind(ApiQueryBindRequest request) {
        BindResult result = platformBindService.queryBind(QueryBindCmd.builder()
                .bindOrderNo(requiredText(request.getBindOrderNo(), "绑卡订单号不能为空"))
                .userId(request.getUserId())
                .operatorUserId(request.getOperatorUserId())
                .extra(request.getExtra())
                .build());
        return toBindOperationResponse(result);
    }

    @Override
    public ApiBindOperationResponse queryBindGroup(ApiQueryBindGroupRequest request) {
        BindResult result = platformBindService.queryBindGroup(
                requiredText(request.getGroupNo(), "绑卡组号不能为空"),
                request.getUserId());
        return toBindOperationResponse(result);
    }

    @Override
    public ApiUnbindCardResponse unbindCard(ApiUnbindCardRequest request) {
        UnbindResult result = platformBindService.unbindCard(UnbindCardCmd.builder()
                .userId(request.getUserId())
                .userCardId(requiredLong(request.getUserCardId(), "绑卡记录ID不能为空"))
                .operatorUserId(request.getOperatorUserId())
                .extra(request.getExtra())
                .build());
        ApiUnbindCardResponse response = new ApiUnbindCardResponse();
        response.setUserCardId(result.getUserCardId());
        response.setUserId(result.getUserId());
        response.setBindOrderNo(result.getBindOrderNo());
        response.setChannelCode(result.getChannelCode());
        response.setBankCardNoMask(result.getBankCardNoMask());
        response.setStatus(result.getStatus());
        response.setChannelTraceNo(result.getChannelTraceNo());
        response.setMessage(result.getMessage());
        return response;
    }

    @Override
    public String handleCallback(String channelCode, String rawBody) {
        return platformCallbackService.handleCallback(
                requiredText(channelCode, "通道编码不能为空"),
                OpType.BIND,
                requiredText(rawBody, "回调报文不能为空"));
    }

    private ApiBindOperationResponse toBindOperationResponse(BindResult result) {
        ApiBindOperationResponse response = new ApiBindOperationResponse();
        response.setBindOrderNo(result.getBindOrderNo());
        response.setGroupNo(result.getGroupNo());
        response.setCurrentChannelCode(result.getCurrentChannelCode());
        response.setStatus(result.getStatus());
        response.setNextAction(result.getNextAction());
        response.setRedirectUrl(result.getRedirectUrl());
        response.setMessage(result.getMessage());
        response.setCurrentRouteIndex(result.getCurrentRouteIndex());
        response.setCompletedChannels(result.getCompletedChannels());
        response.setSuccessChannels(result.getSuccessChannels());
        response.setTotalChannels(result.getTotalChannels());
        response.setBindRoutes(result.getBindRoutes());
        // 仅在绑卡流程已解析出卡信息时回填银行卡详情，避免响应体出现半成品结构。
        if (result.getBankCardInfo() != null) {
            response.setBankCardInfo(ApiBindBankCardInfoResponse.builder()
                    .bankCardNoMask(result.getBankCardInfo().getBankCardNoMask())
                    .bankName(result.getBankCardInfo().getBankName())
                    .bankShortName(result.getBankCardInfo().getBankShortName())
                    .bankCnaps(result.getBankCardInfo().getBankCnaps())
                    .bankCardCodes(result.getBankCardInfo().getBankCardCodes())
                    .userName(result.getBankCardInfo().getUserName())
                    .mobile(result.getBankCardInfo().getMobile())
                    .cardType(result.getBankCardInfo().getCardType())
                    .build());
        }
        return response;
    }

    private Map<String, String> mergeBankCardCodes(ApiInitiateBindRequest request) {
        Map<String, String> result = new LinkedHashMap<String, String>();
        if (isNotEmpty(request.getBankCnapsMap())) {
            request.getBankCnapsMap().forEach((channelCode, bankCode) -> {
                String normalizedChannelCode = trimToNull(channelCode);
                String normalizedBankCode = trimToNull(bankCode);
                if (normalizedChannelCode != null && normalizedBankCode != null) {
                    result.put(normalizedChannelCode, normalizedBankCode);
                }
            });
        }

        // 显式入参优先覆盖 map 中同通道配置，保证本次绑卡按最新值提交。
        String channelCode = trimToNull(request.getChannelCode());
        String bankCardCode = trimToNull(request.getBankCnaps());
        if (channelCode != null && bankCardCode != null) {
            result.put(channelCode, bankCardCode);
        }
        return result;
    }

    private BindMode parseBindMode(String bindMode) {
        String value = requiredText(bindMode, "绑卡模式不能为空");
        try {
            return BindMode.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new PaymentException("INVALID_PARAM", "不支持的绑卡模式: " + value);
        }
    }

    private BindMode parseBindMode(BindMode bindMode) {
        return requiredObject(bindMode, "绑卡模式不能为空");
    }

}
