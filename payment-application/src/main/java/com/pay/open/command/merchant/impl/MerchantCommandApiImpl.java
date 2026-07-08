package com.pay.open.command.merchant.impl;

import com.pay.channel.ChannelResult;
import com.pay.open.command.merchant.MerchantCommandApi;
import com.pay.open.command.merchant.convert.MerchantApiMapper;
import com.pay.open.command.merchant.dto.balance.ApiMerchantQueryBalanceRequest;
import com.pay.open.command.merchant.dto.balance.ApiMerchantQueryBalanceResponse;
import com.pay.open.command.merchant.dto.info.ApiMerchantQueryInfoRequest;
import com.pay.open.command.merchant.dto.info.ApiMerchantQueryInfoResponse;
import com.pay.open.command.merchant.dto.recharge.ApiMerchantRechargeRequest;
import com.pay.open.command.merchant.dto.recharge.ApiMerchantRechargeResponse;
import com.pay.open.command.merchant.dto.transfer.ApiMerchantQueryTransferRequest;
import com.pay.open.command.merchant.dto.transfer.ApiMerchantQueryTransferResponse;
import com.pay.open.command.merchant.dto.transfer.ApiMerchantTransferRequest;
import com.pay.open.command.merchant.dto.transfer.ApiMerchantTransferResponse;
import com.pay.open.command.merchant.dto.withdraw.ApiMerchantWithdrawRequest;
import com.pay.open.command.merchant.dto.withdraw.ApiMerchantWithdrawResponse;
import com.pay.service.merchant.PlatformMerchantService;
import com.pay.service.merchant.command.*;
import com.pay.util.RequestIpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static com.pay.util.PlatformValueUtils.*;

/**
 * 商户开放命令门面，负责商户账务类请求的参数整理和结果映射。
 */
@Service
@RequiredArgsConstructor
public class MerchantCommandApiImpl implements MerchantCommandApi {
    private final PlatformMerchantService platformMerchantService;
    private final MerchantApiMapper merchantApiMapper;

    @Override
    public ApiMerchantQueryInfoResponse queryInfo(ApiMerchantQueryInfoRequest request) {
        MerchantInfoCmd cmd = new MerchantInfoCmd();
        cmd.setChannelCode(requiredText(request.getChannelCode(), "通道不能为空"));
        cmd.setOperatorUserId(requiredText(request.getOperatorUserId(), "操作人不能为空"));
        cmd.setClientIp(requiredText(RequestIpUtil.resolveClientIp(request.getClientIp()), "请求ip不能为空"));
        cmd.setExtra(request.getExtra());
        ChannelResult result = platformMerchantService.info(cmd);
        if (result == null || result.getMerchantResult() == null) {
            return null;
        }
        return merchantApiMapper.toApiMerchantQueryInfoResponse(result.getMerchantResult().getInfo());
    }

    @Override
    public ApiMerchantQueryBalanceResponse queryBalance(ApiMerchantQueryBalanceRequest request) {
        MerchantBalanceCmd cmd = new MerchantBalanceCmd();
        cmd.setChannelCode(requiredText(request.getChannelCode(), "通道不能为空"));
        cmd.setOperatorUserId(requiredText(request.getOperatorUserId(), "操作人不能为空"));
        cmd.setClientIp(requiredText(RequestIpUtil.resolveClientIp(request.getClientIp()), "请求ip不能为空"));
        cmd.setExtra(request.getExtra());
        ChannelResult result = platformMerchantService.balance(cmd);
        if (result == null || result.getMerchantResult() == null) {
            return null;
        }
        return merchantApiMapper.toApiMerchantQueryBalanceResponse(result.getMerchantResult().getBalance());
    }

    @Override
    public ApiMerchantRechargeResponse recharge(ApiMerchantRechargeRequest request) {
        // 充值、转账、提现共用一套归一化策略，避免不同入口出现字段语义漂移。
        MerchantRechargeCmd cmd = new MerchantRechargeCmd();
        cmd.setChannelCode(requiredText(request.getChannelCode(), "通道不能为空"));
        cmd.setOperatorUserId(requiredText(request.getOperatorUserId(), "操作人不能为空"));
        cmd.setClientIp(requiredText(RequestIpUtil.resolveClientIp(request.getClientIp()), "请求ip不能为空"));
        cmd.setRequestNo(requiredText(request.getRequestNo(), "请求号不能为空"));
        cmd.setAmount(requiredLong(request.getAmount(), "充值金额不能为空"));
        cmd.setAccountNo(trimToNull(request.getAccountNo()));
        cmd.setAccountName(trimToNull(request.getAccountName()));
        cmd.setBankCardNo(trimToNull(request.getBankCardNo()));
        cmd.setBankName(trimToNull(request.getBankName()));
        cmd.setBankCode(trimToNull(request.getBankCode()));
        cmd.setBankCnaps(trimToNull(request.getBankCnaps()));
        cmd.setRemark(trimToNull(request.getRemark()));
        cmd.setExtra(request.getExtra());
        return null;//toOperationResponse(platformMerchantService.recharge(cmd));
    }

    @Override
    public ApiMerchantTransferResponse transfer(ApiMerchantTransferRequest request) {
        MerchantTransferCmd cmd = new MerchantTransferCmd();
        cmd.setChannelCode(requiredText(request.getChannelCode(), "通道不能为空"));
        cmd.setOperatorUserId(requiredText(request.getOperatorUserId(), "操作人不能为空"));
        cmd.setClientIp(requiredText(RequestIpUtil.resolveClientIp(request.getClientIp()), "请求ip不能为空"));
        cmd.setRequestNo(requiredText(request.getRequestNo(), "请求号不能为空"));
        cmd.setAmount(requiredLong(request.getAmount(), "转账金额不能为空"));
        cmd.setTargetMerchantId(trimToNull(request.getTargetMerchantId()));
        cmd.setTargetAccountNo(trimToNull(request.getTargetAccountNo()));
        cmd.setTargetAccountName(trimToNull(request.getTargetAccountName()));
        cmd.setBankCardNo(trimToNull(request.getBankCardNo()));
        cmd.setBankName(trimToNull(request.getBankName()));
        cmd.setBankCode(trimToNull(request.getBankCode()));
        cmd.setBankCnaps(trimToNull(request.getBankCnaps()));
        cmd.setMobile(trimToNull(request.getMobile()));
        cmd.setIdCardNo(trimToNull(request.getIdCardNo()));
        cmd.setRemark(trimToNull(request.getRemark()));
        cmd.setExtra(request.getExtra());
        return null;//toOperationResponse(platformMerchantService.transfer(cmd));
    }

    @Override
    public ApiMerchantQueryTransferResponse queryTransfer(ApiMerchantQueryTransferRequest request) {
        MerchantQueryTransferCmd cmd = new MerchantQueryTransferCmd();
        cmd.setChannelCode(requiredText(request.getChannelCode(), "通道不能为空"));
        cmd.setClientIp(requiredText(RequestIpUtil.resolveClientIp(request.getClientIp()), "请求ip不能为空"));
        cmd.setRequestNo(requiredText(request.getRequestNo(), "请求号不能为空"));
        return null;//toOperationResponse(platformMerchantService.queryTransfer(cmd));
    }

    @Override
    public ApiMerchantWithdrawResponse withdraw(ApiMerchantWithdrawRequest request) {
        MerchantWithdrawCmd cmd = new MerchantWithdrawCmd();
        cmd.setChannelCode(requiredText(request.getChannelCode(), "通道不能为空"));
        cmd.setOperatorUserId(requiredText(request.getOperatorUserId(), "操作人不能为空"));
        cmd.setClientIp(requiredText(RequestIpUtil.resolveClientIp(request.getClientIp()), "请求ip不能为空"));
        cmd.setRequestNo(requiredText(request.getRequestNo(), "请求号不能为空"));
        cmd.setAmount(requiredLong(request.getAmount(), "提现金额不能为空"));
        cmd.setBankCardNo(trimToNull(request.getBankCardNo()));
        cmd.setBankName(trimToNull(request.getBankName()));
        cmd.setBankCode(trimToNull(request.getBankCode()));
        cmd.setBankCnaps(trimToNull(request.getBankCnaps()));
        cmd.setAccountName(trimToNull(request.getAccountName()));
        cmd.setMobile(trimToNull(request.getMobile()));
        cmd.setIdCardNo(trimToNull(request.getIdCardNo()));
        cmd.setRemark(trimToNull(request.getRemark()));
        cmd.setExtra(request.getExtra());
        return null;//toOperationResponse(platformMerchantService.withdraw(cmd));
    }
}
