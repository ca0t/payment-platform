package com.pay.open.admin;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.adapter.ChannelRegistry;
import com.pay.adapter.PaymentChannelAdapter;
import com.pay.channel.ChannelResult;
import com.pay.channel.merchant.result.MerchantBalanceResult;
import com.pay.domain.entity.*;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PaySource;
import com.pay.domain.enums.status.CardStatus;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.BindRouteConfigResponse;
import com.pay.open.command.bind.BindCommandApi;
import com.pay.open.command.bind.dto.request.*;
import com.pay.open.command.bind.dto.response.ApiBindBankCardInfoResponse;
import com.pay.open.command.bind.dto.response.ApiBindOperationResponse;
import com.pay.open.command.bind.dto.response.ApiUnbindCardResponse;
import com.pay.open.command.pay.PayCommandApi;
import com.pay.open.command.payout.PayoutCommandApi;
import com.pay.open.command.payout.dto.request.ApiQueryPayoutRequest;
import com.pay.open.command.refund.RefundCommandApi;
import com.pay.open.command.pay.dto.request.ApiCancelPayRequest;
import com.pay.open.command.pay.dto.request.ApiConfirmPayRequest;
import com.pay.open.command.pay.dto.request.ApiInitiatePayRequest;
import com.pay.open.command.payout.dto.request.ApiInitiatePayoutRequest;
import com.pay.open.command.refund.dto.request.ApiInitiateRefundRequest;
import com.pay.open.command.pay.dto.request.ApiQueryPayRequest;
import com.pay.open.command.refund.dto.request.ApiQueryRefundtRequest;
import com.pay.open.command.pay.dto.response.ApiPayOperationResponse;
import com.pay.open.command.refund.dto.response.ApiRefundOperationResponse;
import com.pay.channel.ChannelResult;
import com.pay.channel.merchant.result.MerchantBalanceResult;
import com.pay.domain.entity.PlatformBindCardDO;
import com.pay.domain.entity.PlatformBindGroupDO;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import com.pay.domain.entity.PlatformChannelConfigDO;
import com.pay.domain.entity.PlatformPayoutConfigDO;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PaySource;
import com.pay.domain.enums.status.CardStatus;
import com.pay.exception.PaymentException;
import com.pay.open.command.payout.dto.response.ApiPayoutOperationResponse;
import com.pay.service.PlatformBindCardService;
import com.pay.service.PlatformBindGroupService;
import com.pay.service.PlatformChannelAdapterService;
import com.pay.service.PlatformChannelConfigService;
import com.pay.service.PlatformPayoutConfigService;
import com.pay.service.bind.PlatformBankCardSupportService;
import com.pay.service.bind.command.ResolvedBankSupport;
import com.pay.service.bind.result.VerifyBindCmd;
import com.pay.service.merchant.command.*;
import com.pay.util.PlatformOrderNoGenerator;
import com.pay.service.merchant.PlatformMerchantService;
import com.pay.channel.merchant.result.MerchantResult;
import com.pay.channel.merchant.result.MerchantInfoResult;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TradeTestAdminService {

    private final PlatformChannelConfigService platformChannelConfigService;
    private final PlatformChannelAdapterService platformChannelAdapterService;
    private final PlatformPayoutConfigService platformPayoutConfigService;
    private final PlatformBankCardSupportService platformBankCardSupportService;
    private final PlatformBindCardService platformBindCardService;
    private final PlatformBindGroupService platformBindGroupService;
    private final BindCommandApi bindCommandApi;
    private final PayCommandApi payCommandApi;
    private final PayoutCommandApi payoutCommandApi;
    private final RefundCommandApi refundCommandApi;
    private final ChannelRegistry channelRegistry;
    private final PlatformOrderNoGenerator orderNoGen;
    private final PlatformMerchantService platformMerchantService;

    public BootstrapResponse bootstrap() {
        List<ChannelSummary> channels = platformChannelConfigService.list().stream()
                .sorted(Comparator.comparing(PlatformChannelConfigDO::getChannelCode))
                .map(this::toChannelSummary)
                .collect(Collectors.toList());

        List<AdapterSummary> adapters = listAdapters().stream()
                .sorted(Comparator.comparing(PlatformChannelAdapterDO::getAdapterType))
                .map(this::toAdapterSummary)
                .collect(Collectors.toList());

        return BootstrapResponse.builder()
                .channels(channels)
                .adapters(adapters)
                .bindModes(toEnumOptions(BindMode.values()))
                .payModes(toEnumOptions(PayMode.values()))
                .paySources(toEnumOptions(PaySource.values()))
                .payoutChannelCode(platformPayoutConfigService.selectByKey("GLOBAL_PAYOUT")
                        .map(PlatformPayoutConfigDO::getChannelCode)
                        .orElse(null))
                .build();
    }

    public List<CardSummary> listUserCards(Long userId) {
        if (userId == null) {
            throw new PaymentException("INVALID_PARAM", "用户ID不能为空");
        }
        return platformBindCardService.selectByUserIdAndStatus(userId, CardStatus.ACTIVE.name()).stream()
                .sorted(Comparator.comparing(PlatformBindCardDO::getBoundAt, Comparator.nullsLast(LocalDateTime::compareTo)).reversed())
                .map(this::toCardSummary)
                .collect(Collectors.toList());
    }

    public BankCardVerifyResult verifyBindCard(BindCardVerifyRequest req) {
        String channelCode = required(req.getChannelCode(), "绑卡通道不能为空");
        String bankCardNo = required(req.getBankCardNo(), "银行卡号不能为空");
        String bankName = req.getBankName();
        String bankShortName = req.getBankShortName();
        ResolvedBankSupport result = platformBankCardSupportService.resolve(VerifyBindCmd.builder()
                .channelCode(channelCode)
                .bankCardNo(bankCardNo)
                .bankName(bankName)
                .bankBranchName(req.getBankBranchName())
                .bankShortName(bankShortName)
                .build());
        return BankCardVerifyResult.builder()
                .channelCode(channelCode)
                .supported(result.isSupported())
                .bankCode(result.getBankCode())
                .bankName(result.getBankName())
                .bankBranchName(result.getBankBranchName())
                .bankShortName(result.getBankShortName())
                .source(result.getSource())
                .message("银行卡支持验证通过")
                .build();
    }

    public OperationResult createBindGroup(CreateBindGroupRequest req) {
        ApiBindOperationResponse result = bindCommandApi.createBindGroup(ApiCreateBindGroupRequest.builder()
                .userId(required(req.getUserId(), "用户ID不能为空"))
                .bankCardNo(required(req.getBankCardNo(), "银行卡号不能为空"))
                .bankName(required(req.getBankName(), "开户行不能为空"))
                .bankBranchName(req.getBankBranchName())
                .bankShortName(trimToNull(req.getBankShortName()))
                .mobile(required(req.getMobile(), "手机号不能为空"))
                .userName(required(req.getUserName(), "持卡人不能为空"))
                .idCardNo(required(req.getIdCardNo(), "身份证号不能为空"))
                .cardType(defaultIfBlank(req.getCardType(), "DEBIT"))
                .build());
        return toOperationResult(result);
    }

    public OperationResult queryBindGroup(QueryBindGroupRequest req) {
        ApiBindOperationResponse result = bindCommandApi.queryBindGroup(ApiQueryBindGroupRequest.builder()
                .groupNo(required(req.getGroupNo(), "绑卡组号不能为空"))
                .userId(req.getUserId())
                .build());
        return toOperationResult(result);
    }

    public OperationResult initiateBind(BindTestRequest req) {
        ApiBindOperationResponse result = bindCommandApi.initiateBind(ApiInitiateBindRequest.builder()
                .userId(required(req.getUserId(), "用户ID不能为空"))
                .groupNo(trimToNull(req.getGroupNo()))
                .channelCode(required(req.getChannelCode(), "绑卡通道不能为空"))
                .bindMode(parseBindMode(req.getBindMode()))
                .bankCardNo(required(req.getBankCardNo(), "银行卡号不能为空"))
                .bankName(required(req.getBankName(), "开户行不能为空"))
                .bankBranchName(req.getBankBranchName())
                .bankShortName(trimToNull(req.getBankShortName()))
                .mobile(required(req.getMobile(), "手机号不能为空"))
                .userName(required(req.getUserName(), "持卡人不能为空"))
                .idCardNo(required(req.getIdCardNo(), "身份证号不能为空"))
                .bankCnapsMap(buildBankCardCodes(req.getChannelCode(), req.getBankCnaps()))
                .cardType(defaultIfBlank(req.getCardType(), "DEBIT"))
                .notifyUrl(req.getNotifyUrl())
                .clientIp(req.getClientIp())
                .extra(req.getExtra())
                .build());
        return toOperationResult(result);
    }

    public OperationResult confirmBind(ConfirmBindRequest req) {
        ApiBindOperationResponse result = bindCommandApi.confirmBind(ApiConfirmBindRequest.builder()
                .bindOrderNo(required(req.getBindOrderNo(), "绑卡订单号不能为空"))
                .smsCode(trimToNull(req.getSmsCode()))
                .amount(trimToNull(req.getAmount()))
                .verifyWay(trimToNull(req.getVerifyWay()))
                .cvn2(trimToNull(req.getCvn2()))
                .validDate(trimToNull(req.getValidDate()))
                .extra(req.getExtra())
                .build());
        return toOperationResult(result);
    }

    public OperationResult queryBind(QueryBindRequest req) {
        ApiBindOperationResponse result = bindCommandApi.queryBind(ApiQueryBindRequest.builder()
                .bindOrderNo(required(req.getBindOrderNo(), "绑卡订单号不能为空"))
                .userId(req.getUserId())
                .extra(req.getExtra())
                .build());
        return toOperationResult(result);
    }

    public OperationResult unbindCard(UnbindCardRequest req) {
        ApiUnbindCardResponse result = bindCommandApi.unbindCard(ApiUnbindCardRequest.builder()
                .userId(req.getUserId())
                .userCardId(required(req.getUserCardId(), "绑卡记录ID不能为空"))
                .extra(req.getExtra())
                .build());
        return OperationResult.builder()
                .userCardId(result.getUserCardId())
                .bindOrderNo(result.getBindOrderNo())
                .currentChannelCode(result.getChannelCode())
                .channelTraceNo(result.getChannelTraceNo())
                .status(result.getStatus())
                .message(result.getMessage())
                .build();
    }

    public CallbackResult handleBindCallback(CallbackTestRequest req) {
        return handleCallback(req, bindCommandApi::handleCallback);
    }

    public OperationResult initiatePay(PayTestRequest req) {
        ApiPayOperationResponse result = payCommandApi.initiatePay(toApiInitiatePayRequest(req));
        return OperationResult.builder()
                .payNo(result.getPayNo())
                .status(result.getStatus())
                .nextAction(result.getNextAction() == null ? null : result.getNextAction().name())
                .redirectUrl(result.getRedirectUrl())
                .jsApiParams(result.getJsApiParams())
                .message(result.isForceDeduct() ? result.getMessage() + "（本次为强制扣款）" : result.getMessage())
                .build();
    }

    public OperationResult confirmPay(ConfirmPayRequest req) {
        ApiPayOperationResponse result = payCommandApi.confirmPay(toApiConfirmPayRequest(req));
        return OperationResult.builder()
                .payNo(result.getPayNo())
                .status(result.getStatus())
                .nextAction(result.getNextAction() == null ? null : result.getNextAction().name())
                .redirectUrl(result.getRedirectUrl())
                .jsApiParams(result.getJsApiParams())
                .message(result.getMessage())
                .build();
    }

    public OperationResult cancelPay(CancelPayRequest req) {
        ApiCancelPayRequest request = new ApiCancelPayRequest();
        request.setPayNo(required(req.getPayNo(), "支付单号不能为空"));
        request.setUserId(req.getUserId());
        request.setReason(defaultIfBlank(req.getReason(), "管理后台取消支付测试"));
        request.setExtra(req.getExtra());
        ApiPayOperationResponse result = payCommandApi.cancelPay(request);
        return OperationResult.builder()
                .payNo(result.getPayNo())
                .status(result.getStatus())
                .nextAction(result.getNextAction() == null ? null : result.getNextAction().name())
                .redirectUrl(result.getRedirectUrl())
                .jsApiParams(result.getJsApiParams())
                .message(result.getMessage())
                .build();
    }

    public OperationResult queryPay(QueryPayRequest req) {
        ApiQueryPayRequest request = new ApiQueryPayRequest();
        request.setPayNo(required(req.getPayNo(), "支付单号不能为空"));
        request.setUserId(req.getUserId());
        request.setExtra(req.getExtra());
        ApiPayOperationResponse result = payCommandApi.queryPay(request);
        return OperationResult.builder()
                .payNo(result.getPayNo())
                .status(result.getStatus())
                .nextAction(result.getNextAction() == null ? null : result.getNextAction().name())
                .redirectUrl(result.getRedirectUrl())
                .jsApiParams(result.getJsApiParams())
                .message(result.getMessage())
                .build();
    }

    public CallbackResult handlePayCallback(CallbackTestRequest req) {
        return handleCallback(req, payCommandApi::handleCallback);
    }

    public OperationResult initiatePayout(PayoutTestRequest req) {
        ApiPayoutOperationResponse result = payoutCommandApi.initiatePayout(toApiInitiatePayoutRequest(req));
        return OperationResult.builder()
                .code(result.getCode())
                .payoutNo(result.getPayoutNo())
                .bizOrderNo(result.getBizOrderNo())
                .currentChannelCode(result.getChannelCode())
                .channelTraceNo(result.getChannelTraceNo())
                .status(result.getStatus())
                .nextAction(result.getNextAction() == null ? null : result.getNextAction().name())
                .message(result.getMessage())
                .build();
    }

    @Transactional
    public OperationResult createPayoutCard(CreatePayoutCardRequest req) {
        Long userId = required(req.getUserId(), "用户ID不能为空");
        String channelCode = required(req.getChannelCode(), "代付通道不能为空");
        String bankCardNo = required(req.getBankCardNo(), "银行卡号不能为空");
        String bankName = required(req.getBankName(), "开户行不能为空");
        String userName = required(req.getUserName(), "打款人姓名不能为空");
        String mobile = required(req.getMobile(), "打款人手机号不能为空");
        String idCardNo = required(req.getIdCardNo(), "打款人身份证号不能为空");

        String groupNo = orderNoGen.generateBindGroupNo();
        String bindOrderNo = orderNoGen.generateBindOrderNo();

        PlatformBindGroupDO group = new PlatformBindGroupDO();
        group.setGroupNo(groupNo);
        group.setUserId(userId);
        group.setBankCardNoEnc(bankCardNo);
        group.setBankCardNoMask(maskBankCardNo(bankCardNo));
        group.setBankName(bankName);
        group.setBankShortName(trimToNull(req.getBankShortName()));
        group.setMobile(mobile);
        group.setUserName(userName);
        group.setIdCardNoEnc(idCardNo);
        group.setCardType(defaultIfBlank(req.getCardType(), "DEBIT"));
        group.setRouteSnapshot(channelCode);
        group.setTotalChannels(1);
        group.setTriedChannels(1);
        group.setSuccessChannels(1);
        group.setStatus(ChannelResult.Status.SUCCESS);
        platformBindGroupService.save(group);

        PlatformBindCardDO card = new PlatformBindCardDO();
        card.setUserId(userId);
        card.setBindGroupNo(groupNo);
        card.setChannelCode(channelCode);
        card.setBindOrderNo(bindOrderNo);
        card.setAuthCodeEnc("MANUAL_PAYOUT_CARD_" + bindOrderNo);
        card.setBankCardNoMask(maskBankCardNo(bankCardNo));
        card.setUserName(userName);
        card.setMobile(mobile);
        card.setBankName(bankName);
        card.setBankCode(trimToNull(req.getBankCode()));
        card.setBankCardCode(trimToNull(req.getBankCardCode()));
        card.setBankCardCnaps(trimToNull(req.getBankCnaps()));
        card.setCardType(defaultIfBlank(req.getCardType(), "DEBIT"));
        card.setPayTypeLabel(defaultIfBlank(req.getPayTypeLabel(), "手工添加打款卡"));
        card.setStatus(CardStatus.ACTIVE);
        platformBindCardService.save(card);

        return OperationResult.builder()
                .groupNo(groupNo)
                .bindOrderNo(bindOrderNo)
                .userCardId(card.getId())
                .currentChannelCode(channelCode)
                .status(ChannelResult.Status.SUCCESS)
                .message("打款银行卡已创建")
                .build();
    }

    public OperationResult queryPayout(QueryPayoutRequest req) {
        ApiPayoutOperationResponse result = payoutCommandApi.queryPayout(ApiQueryPayoutRequest.builder()
                .payoutNo(required(req.getPayoutNo(), "代付单号不能为空"))
                .extra(req.getExtra())
                .build());
        return OperationResult.builder()
                .payoutNo(result.getPayoutNo())
                .bizOrderNo(result.getBizOrderNo())
                .currentChannelCode(result.getChannelCode())
                .channelTraceNo(result.getChannelTraceNo())
                .status(result.getStatus())
                .message(result.getMessage())
                .build();
    }

    public CallbackResult handlePayoutCallback(CallbackTestRequest req) {
        return handleCallback(req, payoutCommandApi::handleCallback);
    }

    public OperationResult initiateRefund(RefundTestRequest req) {
        ApiRefundOperationResponse result = refundCommandApi.initiateRefund(toApiInitiateRefundRequest(req));
        return OperationResult.builder()
                .refundNo(result.getRefundNo())
                .status(result.getStatus())
                .message(result.getMessage())
                .build();
    }

    public OperationResult queryRefund(QueryRefundRequest req) {
        String refundNo = required(req.getRefundNo(), "退款单号不能为空");
        ApiRefundOperationResponse result = refundCommandApi.queryRefund(ApiQueryRefundtRequest.builder()
                .refundNo(refundNo)
                .build());
        return OperationResult.builder()
                .refundNo(result.getRefundNo())
                .status(result.getStatus())
                .message(result.getMessage())
                .build();
    }

    public CallbackResult handleRefundCallback(CallbackTestRequest req) {
        return handleCallback(req, refundCommandApi::handleCallback);
    }

    public OperationResult merchantBalance(MerchantBalanceTestRequest req) {
        MerchantBalanceCmd cmd = new MerchantBalanceCmd();
        cmd.setChannelCode(required(req.getChannelCode(), "通道编码不能为空"));
        cmd.setOperatorUserId(defaultIfBlank(req.getOperatorUserId(), "trade-test"));
        cmd.setClientIp(defaultIfBlank(req.getClientIp(), "127.0.0.1"));
        cmd.setExtra(req.getExtra());
        ChannelResult result = platformMerchantService.balance(cmd);
        return toMerchantOperationResult("BALANCE", result);
    }

    public OperationResult merchantRecharge(MerchantRechargeTestRequest req) {
        MerchantRechargeCmd cmd = new MerchantRechargeCmd();
        cmd.setChannelCode(required(req.getChannelCode(), "通道编码不能为空"));
        cmd.setOperatorUserId(defaultIfBlank(req.getOperatorUserId(), "trade-test"));
        cmd.setClientIp(defaultIfBlank(req.getClientIp(), "127.0.0.1"));
        cmd.setRequestNo(defaultIfBlank(req.getRequestNo(), "MR" + System.currentTimeMillis()));
        cmd.setAmount(required(req.getAmount(), "充值金额不能为空"));
        cmd.setAccountNo(trimToNull(req.getAccountNo()));
        cmd.setAccountName(trimToNull(req.getAccountName()));
        cmd.setBankCardNo(trimToNull(req.getBankCardNo()));
        cmd.setBankName(trimToNull(req.getBankName()));
        cmd.setBankCode(trimToNull(req.getBankCode()));
        cmd.setBankCnaps(trimToNull(req.getBankCnaps()));
        cmd.setRemark(trimToNull(req.getRemark()));
        cmd.setExtra(req.getExtra());
        ChannelResult result = platformMerchantService.recharge(cmd);
        return toMerchantOperationResult("RECHARGE", result);
    }

    public OperationResult merchantTransfer(MerchantTransferTestRequest req) {
        MerchantTransferCmd cmd = new MerchantTransferCmd();
        cmd.setChannelCode(required(req.getChannelCode(), "通道编码不能为空"));
        cmd.setOperatorUserId(defaultIfBlank(req.getOperatorUserId(), "trade-test"));
        cmd.setClientIp(defaultIfBlank(req.getClientIp(), "127.0.0.1"));
        cmd.setRequestNo(defaultIfBlank(req.getRequestNo(), "MT" + System.currentTimeMillis()));
        cmd.setAmount(required(req.getAmount(), "转账金额不能为空"));
        cmd.setTargetMerchantId(trimToNull(req.getTargetMerchantId()));
        cmd.setTargetAccountNo(trimToNull(req.getTargetAccountNo()));
        cmd.setTargetAccountName(trimToNull(req.getTargetAccountName()));
        cmd.setBankCardNo(trimToNull(req.getBankCardNo()));
        cmd.setBankName(trimToNull(req.getBankName()));
        cmd.setBankCode(trimToNull(req.getBankCode()));
        cmd.setBankCnaps(trimToNull(req.getBankCnaps()));
        cmd.setMobile(trimToNull(req.getMobile()));
        cmd.setIdCardNo(trimToNull(req.getIdCardNo()));
        cmd.setRemark(trimToNull(req.getRemark()));
        cmd.setExtra(req.getExtra());
        ChannelResult result = platformMerchantService.transfer(cmd);
        return toMerchantOperationResult("TRANSFER", result);
    }

    public OperationResult queryMerchantTransfer(MerchantTransferTestRequest req) {
        MerchantQueryTransferCmd cmd = new MerchantQueryTransferCmd();
        cmd.setChannelCode(required(req.getChannelCode(), "通道编码不能为空"));
        cmd.setClientIp(defaultIfBlank(req.getClientIp(), "127.0.0.1"));
        cmd.setRequestNo(required(req.getRequestNo(), "转账单号不能为空"));
        ChannelResult result = platformMerchantService.queryTransfer(cmd);
        return toMerchantOperationResult("QUERY_TRANSFER", result);
    }

    public OperationResult merchantWithdraw(MerchantWithdrawTestRequest req) {
        MerchantWithdrawCmd cmd = new MerchantWithdrawCmd();
        cmd.setChannelCode(required(req.getChannelCode(), "通道编码不能为空"));
        cmd.setOperatorUserId(defaultIfBlank(req.getOperatorUserId(), "trade-test"));
        cmd.setClientIp(defaultIfBlank(req.getClientIp(), "127.0.0.1"));
        cmd.setRequestNo(defaultIfBlank(req.getRequestNo(), "MW" + System.currentTimeMillis()));
        cmd.setAmount(required(req.getAmount(), "提现金额不能为空"));
        cmd.setBankCardNo(trimToNull(req.getBankCardNo()));
        cmd.setBankName(trimToNull(req.getBankName()));
        cmd.setBankCode(trimToNull(req.getBankCode()));
        cmd.setBankCnaps(trimToNull(req.getBankCnaps()));
        cmd.setAccountName(trimToNull(req.getAccountName()));
        cmd.setMobile(trimToNull(req.getMobile()));
        cmd.setIdCardNo(trimToNull(req.getIdCardNo()));
        cmd.setRemark(trimToNull(req.getRemark()));
        cmd.setExtra(req.getExtra());
        ChannelResult result = platformMerchantService.withdraw(cmd);
        return toMerchantOperationResult("WITHDRAW", result);
    }

    public OperationResult merchantRegister(MerchantRegisterTestRequest req) {
        MerchantRegisterCmd cmd = new MerchantRegisterCmd();
        cmd.setChannelCode(required(req.getChannelCode(), "通道编码不能为空"));
        cmd.setOperatorUserId(defaultIfBlank(req.getOperatorUserId(), "trade-test"));
        cmd.setClientIp(defaultIfBlank(req.getClientIp(), "127.0.0.1"));
        cmd.setMerchantName(trimToNull(req.getMerchantName()));
        cmd.setMerchantShortName(trimToNull(req.getMerchantShortName()));
        cmd.setMerchantType(trimToNull(req.getMerchantType()));
        cmd.setMerchantCreditCode(trimToNull(req.getMerchantCreditCode()));
        cmd.setMerchantAddress(trimToNull(req.getMerchantAddress()));
        cmd.setLegalName(trimToNull(req.getLegalName()));
        cmd.setLegalCardType(trimToNull(req.getLegalCardType()));
        cmd.setLegalCardId(trimToNull(req.getLegalCardId()));
        cmd.setLegalMobile(trimToNull(req.getLegalMobile()));
        cmd.setLegalEmail(trimToNull(req.getLegalEmail()));
        cmd.setContactName(trimToNull(req.getContactName()));
        cmd.setContactMobile(trimToNull(req.getContactMobile()));
        cmd.setContactEmail(trimToNull(req.getContactEmail()));
        cmd.setAccountType(trimToNull(req.getAccountType()));
        cmd.setAccountName(trimToNull(req.getAccountName()));
        cmd.setAccountNo(trimToNull(req.getAccountNo()));
        cmd.setBankName(trimToNull(req.getBankName()));
        cmd.setBankCode(trimToNull(req.getBankCode()));
        cmd.setBankBranchName(trimToNull(req.getBankBranchName()));
        cmd.setBankBranchCode(trimToNull(req.getBankBranchCode()));
        cmd.setUnionPayCode(trimToNull(req.getUnionPayCode()));
        cmd.setBankProvinceId(trimToNull(req.getBankProvinceId()));
        cmd.setBankCityId(trimToNull(req.getBankCityId()));
        cmd.setBankDistrictId(trimToNull(req.getBankDistrictId()));
        cmd.setIndustryCode(trimToNull(req.getIndustryCode()));
        cmd.setBusinessScope(trimToNull(req.getBusinessScope()));
        cmd.setSettleCycle(trimToNull(req.getSettleCycle()));
        cmd.setSettleMode(trimToNull(req.getSettleMode()));
        cmd.setPayRate(req.getPayRate());
        cmd.setWithdrawRate(req.getWithdrawRate());
        cmd.setPlatformType(trimToNull(req.getPlatformType()));
        cmd.setNotifyUrl(trimToNull(req.getNotifyUrl()));
        cmd.setServicePhone(trimToNull(req.getServicePhone()));
        cmd.setProductDescription(trimToNull(req.getProductDescription()));
        cmd.setExtra(req.getExtra());
        ChannelResult result = platformMerchantService.register(cmd);
        return toMerchantOperationResult("REGISTER", result);
    }

    public OperationResult merchantQuery(MerchantQueryTestRequest req) {
        MerchantQueryCmd cmd = new MerchantQueryCmd();
        cmd.setChannelCode(required(req.getChannelCode(), "通道编码不能为空"));
        cmd.setOperatorUserId(defaultIfBlank(req.getOperatorUserId(), "trade-test"));
        cmd.setClientIp(defaultIfBlank(req.getClientIp(), "127.0.0.1"));
        cmd.setExtra(req.getExtra());
        MerchantResult result = platformMerchantService.query(cmd);
        return toMerchantQueryResult(result);
    }

    private OperationResult toMerchantQueryResult(MerchantResult result) {
        MerchantBalanceResult balance = result == null ? null : result.getBalance();
        MerchantInfoResult info = result == null ? null : result.getInfo();
        return OperationResult.builder()
                .merchantOperation("QUERY")
                .status(ChannelResult.Status.SUCCESS)
                .message("商户信息查询完成")
                .merchantBalance(balance)
                .merchantInfo(info)
                .build();
    }

    private CallbackResult handleCallback(CallbackTestRequest req, CallbackInvoker callbackInvoker) {
        String channelCode = required(req.getChannelCode(), "通道编码不能为空");
        String rawBody = required(req.getRawBody(), "回调报文不能为空");
        String response = callbackInvoker.handle(channelCode, rawBody);
        return CallbackResult.builder()
                .channelCode(channelCode)
                .rawResponse(response)
                .message("回调通知处理完成")
                .build();
    }

    private OperationResult toOperationResult(ApiBindOperationResponse result) {
        return OperationResult.builder()
                .bindOrderNo(result.getBindOrderNo())
                .groupNo(result.getGroupNo())
                .currentChannelCode(result.getCurrentChannelCode())
                .status(result.getStatus())
                .nextAction(result.getNextAction() == null ? null : result.getNextAction().name())
                .redirectUrl(result.getRedirectUrl())
                .message(result.getMessage())
                .currentRouteIndex(result.getCurrentRouteIndex())
                .completedChannels(result.getCompletedChannels())
                .successChannels(result.getSuccessChannels())
                .totalChannels(result.getTotalChannels())
                .bindRoutes(result.getBindRoutes())
                .bankCardInfo(toBankCardInfo(result.getBankCardInfo()))
                .build();
    }

    private OperationResult toMerchantOperationResult(String operation, ChannelResult result) {
        MerchantBalanceResult balance = result == null || result.getMerchantResult() == null
                ? null
                : result.getMerchantResult().getBalance();
        return OperationResult.builder()
                .merchantOperation(operation)
                .currentChannelCode(result == null ? null : result.getChannelCode())
                .requestId(result == null ? null : result.getTraceNo())
                .channelTraceNo(result == null ? null : result.getChannelTraceNo())
                .status(result == null ? null : result.getStatus())
                .message(resolveMerchantMessage(operation, result))
                .merchantBalance(balance)
                .rawResponse(result == null ? null : result.getRawResponse())
                .extResponse(result == null ? null : result.getExtResponse())
                .build();
    }

    private String resolveMerchantMessage(String operation, ChannelResult result) {
        if (result == null) {
            return "商户操作无返回结果";
        }
        if (trimToNull(result.getFailMsg()) != null) {
            return result.getFailMsg();
        }
        if (result.getStatus() == ChannelResult.Status.SUCCESS) {
            return "商户" + operation + "测试完成";
        }
        if (result.getStatus() == ChannelResult.Status.PROCESSING) {
            return "商户" + operation + "处理中";
        }
        return "商户" + operation + "测试完成";
    }

    private ApiInitiatePayRequest toApiInitiatePayRequest(PayTestRequest req) {
        ApiInitiatePayRequest request = new ApiInitiatePayRequest();
        request.setBizOrderNo(required(req.getBizOrderNo(), "业务订单号不能为空"));
        request.setBizBillNo(defaultIfBlank(req.getBizBillNo(), req.getBizOrderNo()));
        request.setBillType(trimToNull(req.getBillType()));
        request.setTotalBillAmount(req.getTotalBillAmount() != null ? req.getTotalBillAmount() : req.getAmount());
        request.setAmount(required(req.getAmount(), "支付金额不能为空"));
        request.setChannelCode(required(req.getChannelCode(), "支付通道不能为空"));
        request.setPayMode(req.getPayMode());
        request.setPaySource(req.getPaySource());
        request.setUserCardId(req.getUserCardId());
        request.setUserId(required(req.getUserId(), "用户ID不能为空"));
        request.setNotifyUrl(defaultIfBlank(req.getNotifyUrl(), "https://example.com/payment/test/notify"));
        request.setSubject(defaultIfBlank(req.getSubject(), req.getBizOrderNo()));
        request.setWechatEnv(Boolean.TRUE.equals(req.getWechatEnv()));
        request.setAlipayEnv(Boolean.TRUE.equals(req.getAlipayEnv()));
        request.setQuickPayEnabled(Boolean.TRUE.equals(req.getQuickPayEnabled()));
        request.setForceDeduct(Boolean.TRUE.equals(req.getForceDeduct()));
        request.setOperatorUserId(trimToNull(req.getOperatorUserId()));
        request.setRemark(trimToNull(req.getRemark()));
        request.setExtra(req.getExtra());
        return request;
    }

    private ApiConfirmPayRequest toApiConfirmPayRequest(ConfirmPayRequest req) {
        ApiConfirmPayRequest request = new ApiConfirmPayRequest();
        request.setPayNo(required(req.getPayNo(), "支付单号不能为空"));
        request.setSmsCode(required(req.getSmsCode(), "短信验证码不能为空"));
        request.setUserId(required(req.getUserId(), "用户ID不能为空"));
        request.setExtra(req.getExtra());
        return request;
    }

    private ApiInitiatePayoutRequest toApiInitiatePayoutRequest(PayoutTestRequest req) {
        ApiInitiatePayoutRequest request = new ApiInitiatePayoutRequest();
        request.setBizOrderNo(required(req.getBizOrderNo(), "业务订单号不能为空"));
        request.setChannelCode(trimToNull(req.getChannelCode()));
        request.setUserId(required(req.getUserId(), "用户ID不能为空"));
        request.setAmount(required(req.getAmount(), "代付金额不能为空"));
        request.setUserCardId(req.getUserCardId());
        request.setIdCardNo(req.getIdCardNo());
        request.setExtra(req.getExtra());
        return request;
    }

    private ApiInitiateRefundRequest toApiInitiateRefundRequest(RefundTestRequest req) {
        ApiInitiateRefundRequest request = new ApiInitiateRefundRequest();
        request.setPayNo(required(req.getPayNo(), "支付单号不能为空"));
        request.setRefundAmount(required(req.getRefundAmount(), "退款金额不能为空"));
        request.setReason(defaultIfBlank(req.getReason(), "管理后台退款测试"));
        request.setExtra(req.getExtra());
        return request;
    }

    private ChannelSummary toChannelSummary(PlatformChannelConfigDO response) {
        return ChannelSummary.builder()
                .channelCode(response.getChannelCode())
                .channelName(response.getChannelName())
                .adapterType(response.getAdapterType())
                .enabled(response.getStatus() == 1)
                .adapterRegistered(channelRegistry.containsAdapterType(response.getAdapterType()))
                .supportPayout(response.isSupportPayout())
                .supportRefund(response.isSupportRefund())
                .supportUnbind(response.isSupportUnbind())
                .supportCancel(response.isSupportCancel())
                .supportedBindModes(parseBindModes(response.getBindModes()))
                .supportedPayModes(parsePayModes(response.getPayModes()))
                .build();
    }

    private AdapterSummary toAdapterSummary(PlatformChannelAdapterDO item) {
        return AdapterSummary.builder()
                .adapterType(item.getAdapterType())
                .adapterName(item.getAdapterName())
                .build();
    }

    private CardSummary toCardSummary(PlatformBindCardDO card) {
        return CardSummary.builder()
                .id(card.getId())
                .userId(card.getUserId())
                .channelCode(card.getChannelCode())
                .bindOrderNo(card.getBindOrderNo())
                .bindGroupNo(card.getBindGroupNo())
                .bankCardNoMask(card.getBankCardNoMask())
                .cardType(card.getCardType())
                .payTypeLabel(card.getPayTypeLabel())
                .status(card.getStatus())
                .boundAt(card.getBoundAt())
                .build();
    }

    private List<EnumOption> toEnumOptions(BindMode[] values) {
        return java.util.Arrays.stream(values)
                .map(item -> new EnumOption(item.name(), item.getDesc()))
                .collect(Collectors.toList());
    }

    private List<EnumOption> toEnumOptions(PayMode[] values) {
        return java.util.Arrays.stream(values)
                .map(item -> new EnumOption(item.name(), item.getDesc()))
                .collect(Collectors.toList());
    }

    private List<EnumOption> toEnumOptions(PaySource[] values) {
        return java.util.Arrays.stream(values)
                .map(item -> new EnumOption(item.name(), item.getDesc()))
                .collect(Collectors.toList());
    }

    private List<PlatformChannelAdapterDO> listAdapters() {
        Map<String, PlatformChannelAdapterDO> merged = new LinkedHashMap<>();
        platformChannelAdapterService.list().forEach(item -> merged.put(item.getAdapterType(), item));
        for (PaymentChannelAdapter adapter : channelRegistry.allAdapter()) {
            PlatformChannelAdapterDO item = merged.computeIfAbsent(adapter.adapterType(), key -> {
                PlatformChannelAdapterDO created = new PlatformChannelAdapterDO();
                created.setAdapterType(adapter.adapterType());
                created.setAdapterName(adapter.adapterName());
                return created;
            });
            if (item.getAdapterName() == null || item.getAdapterName().trim().isEmpty()) {
                item.setAdapterName(adapter.adapterName());
            }
        }
        return merged.values().stream().collect(Collectors.toList());
    }

    private List<BindMode> parseBindModes(String bindModes) {
        String value = trimToNull(bindModes);
        if (value == null) {
            return java.util.Collections.emptyList();
        }
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .map(BindMode::valueOf)
                .collect(Collectors.toList());
    }

    private List<PayMode> parsePayModes(String payModes) {
        String value = trimToNull(payModes);
        if (value == null) {
            return java.util.Collections.emptyList();
        }
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .map(PayMode::valueOf)
                .collect(Collectors.toList());
    }

    private BindMode parseBindMode(String bindMode) {
        String value = required(bindMode, "绑卡模式不能为空");
        try {
            return BindMode.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new PaymentException("INVALID_PARAM", "不支持的绑卡模式: " + value);
        }
    }

    private PayMode parsePayMode(String payMode) {
        String value = trimToNull(payMode);
        if (value == null) {
            return null;
        }
        try {
            return PayMode.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new PaymentException("INVALID_PARAM", "不支持的支付模式: " + value);
        }
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private <T> List<T> defaultList(List<T> values) {
        return values == null ? java.util.Collections.emptyList() : values;
    }

    private String required(String value, String message) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            throw new PaymentException("INVALID_PARAM", message);
        }
        return trimmed;
    }

    private Long required(Long value, String message) {
        if (value == null) {
            throw new PaymentException("INVALID_PARAM", message);
        }
        return value;
    }

    private String defaultIfBlank(String value, String defaultValue) {
        String trimmed = trimToNull(value);
        return trimmed == null ? defaultValue : trimmed;
    }

    private String maskBankCardNo(String bankCardNo) {
        String normalized = trimToNull(bankCardNo);
        if (normalized == null || normalized.length() <= 8) {
            return normalized;
        }
        return normalized.substring(0, 4) + "****" + normalized.substring(normalized.length() - 4);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private java.util.Map<String, String> buildBankCardCodes(String channelCode, String bankCnaps) {
        String normalizedChannelCode = trimToNull(channelCode);
        String normalizedBankCnaps = trimToNull(bankCnaps);
        if (normalizedChannelCode == null || normalizedBankCnaps == null) {
            return java.util.Collections.emptyMap();
        }
        java.util.Map<String, String> result = new java.util.LinkedHashMap<String, String>();
        result.put(normalizedChannelCode, normalizedBankCnaps);
        return result;
    }

    private String buildBindVerifyBizNo(String channelCode) {
        return "BVERIFY-" + channelCode + "-" + System.currentTimeMillis();
    }

    private BankCardInfo toBankCardInfo(ApiBindBankCardInfoResponse response) {
        if (response == null) {
            return null;
        }
        return BankCardInfo.builder()
                .bankCardNoMask(response.getBankCardNoMask())
                .bankName(response.getBankName())
                .bankShortName(response.getBankShortName())
                .bankCnaps(response.getBankCnaps())
                .bankCardCodes(response.getBankCardCodes())
                .userName(response.getUserName())
                .mobile(response.getMobile())
                .cardType(response.getCardType())
                .build();
    }

    @Data
    @Builder
    public static class BootstrapResponse {
        private List<AdapterSummary> adapters;
        private List<ChannelSummary> channels;
        private List<EnumOption> bindModes;
        private List<EnumOption> payModes;
        private List<EnumOption> paySources;
        private String payoutChannelCode;
    }

    @Data
    @Builder
    public static class AdapterSummary {
        private String adapterType;
        private String adapterName;
    }

    @Data
    @Builder
    public static class ChannelSummary {
        private String channelCode;
        private String channelName;
        private String adapterType;
        private boolean enabled;
        private boolean adapterRegistered;
        private boolean supportPayout;
        private boolean supportRefund;
        private boolean supportUnbind;
        private boolean supportCancel;
        private List<BindMode> supportedBindModes;
        private List<PayMode> supportedPayModes;
    }

    @Data
    @Builder
    public static class CardSummary {
        private Long id;
        private Long userId;
        private String channelCode;
        private String bindOrderNo;
        private String bindGroupNo;
        private String bankCardNoMask;
        private String cardType;
        private String payTypeLabel;
        private CardStatus status;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime boundAt;
    }

    @Data
    @Builder
    public static class OperationResult {
        private String requestId;
        private String bindOrderNo;
        private String code;
        private String bizOrderNo;
        private String groupNo;
        private String currentChannelCode;
        private String payNo;
        private String payoutNo;
        private String refundNo;
        private Long userCardId;
        private ChannelResult.Status status;
        /**
         * 收款人证件号
         */
        private String idCardNo;
        private String nextAction;
        private String channelTraceNo;
        private String redirectUrl;
        private String jsApiParams;
        private String message;
        private String merchantOperation;
        private MerchantBalanceResult merchantBalance;
        private MerchantInfoResult merchantInfo;
        private Object rawResponse;
        private Map<String, String> extResponse;
        private Integer currentRouteIndex;
        private Integer completedChannels;
        private Integer successChannels;
        private Integer totalChannels;
        private List<BindRouteConfigResponse> bindRoutes;
        private BankCardInfo bankCardInfo;
    }

    @Data
    @Builder
    public static class BankCardInfo {
        private String bankCardNoMask;
        private String bankName;
        private String bankShortName;
        private String bankCnaps;
        private Map<String, String> bankCardCodes;
        private String userName;
        private String mobile;
        private String cardType;
    }

    @Data
    @Builder
    public static class BankCardVerifyResult {
        private String channelCode;
        private Boolean supported;
        private String bankCode;
        private String bankName;
        private String bankBranchName;
        private String bankShortName;
        private String source;
        private String message;
    }

    @Data
    @Builder
    public static class CallbackResult {
        private String channelCode;
        private String rawResponse;
        private String message;
    }

    @Data
    public static class EnumOption {
        private final String value;
        private final String label;
    }

    @Data
    public static class CreateBindGroupRequest {
        private Long userId;
        private String bankCardNo;
        private String bankName;
        /**
         * 支行名称
         */
        private String bankBranchName;
        private String bankShortName;
        private String mobile;
        private String userName;
        private String idCardNo;
        private String cardType;
    }

    @Data
    public static class QueryBindGroupRequest {
        private String groupNo;
        private Long userId;
    }

    @Data
    public static class BindTestRequest {
        private String bindOrderNo;
        private String bizOrderNo;
        private Long userId;
        private String groupNo;
        private String channelCode;
        private String bindMode;
        private String bankCardNo;
        private String bankName;
        /**
         * 支行名称
         */
        private String bankBranchName;
        private String bankShortName;
        private String bankCnaps;
        private String mobile;
        private String userName;
        private String idCardNo;
        private String cardType;
        //回调地址
        private String notifyUrl;
        private String clientIp;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class BindCardVerifyRequest {
        private String channelCode;
        private String bankCardNo;
        private String bankName;
        private String bankBranchName;
        private String bankShortName;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class ConfirmBindRequest {
        private String bindOrderNo;
        private String smsCode;
        private String amount;
        private String verifyWay;
        private String cvn2;
        private String validDate;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class QueryBindRequest {
        private String bindOrderNo;
        private Long userId;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class UnbindCardRequest {
        private Long userId;
        private Long userCardId;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class CallbackTestRequest {
        private String channelCode;
        private String rawBody;
    }

    @Data
    public static class PayTestRequest {
        private String bizOrderNo;
        private String bizBillNo;
        private String billType;
        private Long totalBillAmount;
        private Long amount;
        private String channelCode;
        private PayMode payMode;
        private PaySource paySource;
        private Long userCardId;
        private Long userId;
        private String notifyUrl;
        private String subject;
        private Boolean wechatEnv;
        private Boolean alipayEnv;
        private Boolean quickPayEnabled;
        private Boolean forceDeduct;
        private String operatorUserId;
        private String remark;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class ConfirmPayRequest {
        private String payNo;
        private String smsCode;
        private Long userId;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class CancelPayRequest {
        private String payNo;
        private Long userId;
        private String reason;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class QueryPayRequest {
        private String payNo;
        private Long userId;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class PayoutTestRequest {
        private String bizOrderNo;
        private String channelCode;
        private Long userId;
        private Long amount;
        private Long userCardId;
        /**
         * 收款人证件号
         */
        private String idCardNo;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class CreatePayoutCardRequest {
        private Long userId;
        private String channelCode;
        private String bankCardNo;
        private String bankName;
        private String bankShortName;
        private String bankCardCode;
        private String bankCode;
        private String bankCnaps;
        private String userName;
        private String mobile;
        private String idCardNo;
        private String cardType;
        private String payTypeLabel;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class QueryPayoutRequest {
        private String payoutNo;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class RefundTestRequest {
        private String payNo;
        private Long refundAmount;
        private String reason;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class QueryRefundRequest {
        private String refundNo;
        //额外参数
        private Map<String, String> extra;
    }

    @Data
    public static class MerchantBaseTestRequest {
        private String channelCode;
        private String operatorUserId;
        private String clientIp;
        private Map<String, String> extra;
    }

    @Data
    @lombok.EqualsAndHashCode(callSuper = true)
    public static class MerchantBalanceTestRequest extends MerchantBaseTestRequest {
    }

    @Data
    @lombok.EqualsAndHashCode(callSuper = true)
    public static class MerchantQueryTestRequest extends MerchantBaseTestRequest {
    }

    @Data
    @lombok.EqualsAndHashCode(callSuper = true)
    public static class MerchantRechargeTestRequest extends MerchantBaseTestRequest {
        private String requestNo;
        private Long amount;
        private String accountNo;
        private String accountName;
        private String bankCardNo;
        private String bankName;
        private String bankCode;
        private String bankCnaps;
        private String remark;
    }

    @Data
    @lombok.EqualsAndHashCode(callSuper = true)
    public static class MerchantTransferTestRequest extends MerchantBaseTestRequest {
        private String requestNo;
        private Long amount;
        private String targetMerchantId;
        private String targetAccountNo;
        private String targetAccountName;
        private String bankCardNo;
        private String bankName;
        private String bankCode;
        private String bankCnaps;
        private String mobile;
        private String idCardNo;
        private String remark;
    }

    @Data
    @lombok.EqualsAndHashCode(callSuper = true)
    public static class MerchantWithdrawTestRequest extends MerchantBaseTestRequest {
        private String requestNo;
        private Long amount;
        private String bankCardNo;
        private String bankName;
        private String bankCode;
        private String bankCnaps;
        private String accountName;
        private String mobile;
        private String idCardNo;
        private String remark;
    }

    @Data
    @lombok.EqualsAndHashCode(callSuper = true)
    public static class MerchantRegisterTestRequest extends MerchantBaseTestRequest {
        private String merchantName;
        private String merchantShortName;
        private String merchantType;
        private String merchantCreditCode;
        private String merchantAddress;
        private String legalName;
        private String legalCardType;
        private String legalCardId;
        private String legalMobile;
        private String legalEmail;
        private String contactName;
        private String contactMobile;
        private String contactEmail;
        private String accountType;
        private String accountName;
        private String accountNo;
        private String bankName;
        private String bankCode;
        private String bankBranchName;
        private String bankBranchCode;
        private String unionPayCode;
        private String bankProvinceId;
        private String bankCityId;
        private String bankDistrictId;
        private String industryCode;
        private String businessScope;
        private String settleCycle;
        private String settleMode;
        private BigDecimal payRate;
        private BigDecimal withdrawRate;
        private String platformType;
        private String notifyUrl;
        private String servicePhone;
        private String productDescription;
    }

    private interface CallbackInvoker {
        String handle(String channelCode, String rawBody);
    }
}
