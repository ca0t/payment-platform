package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.TradeTestAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/test")
@RequiredArgsConstructor
public class TradeTestAdminController {

    private final TradeTestAdminService tradeTestAdminService;

    @GetMapping("/bootstrap")
    public ApiResponse<TradeTestAdminService.BootstrapResponse> bootstrap() {
        return ApiResponse.ok(tradeTestAdminService.bootstrap());
    }

    @GetMapping("/cards")
    public ApiResponse<List<TradeTestAdminService.CardSummary>> cards(@RequestParam Long userId) {
        return ApiResponse.ok(tradeTestAdminService.listUserCards(userId));
    }

    @PostMapping("/bind/initiate")
    public ApiResponse<TradeTestAdminService.OperationResult> initiateBind(
            @RequestBody TradeTestAdminService.BindTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.initiateBind(req));
    }

    @PostMapping("/bind/group/create")
    public ApiResponse<TradeTestAdminService.OperationResult> createBindGroup(
            @RequestBody TradeTestAdminService.CreateBindGroupRequest req) {
        return ApiResponse.ok(tradeTestAdminService.createBindGroup(req));
    }

    @PostMapping("/bind/group/query")
    public ApiResponse<TradeTestAdminService.OperationResult> queryBindGroup(
            @RequestBody TradeTestAdminService.QueryBindGroupRequest req) {
        return ApiResponse.ok(tradeTestAdminService.queryBindGroup(req));
    }

    @PostMapping("/bind/verify-bank-card")
    public ApiResponse<TradeTestAdminService.BankCardVerifyResult> verifyBindCard(
            @RequestBody TradeTestAdminService.BindCardVerifyRequest req) {
        return ApiResponse.ok(tradeTestAdminService.verifyBindCard(req));
    }

    @PostMapping("/bind/confirm")
    public ApiResponse<TradeTestAdminService.OperationResult> confirmBind(
            @RequestBody TradeTestAdminService.ConfirmBindRequest req) {
        return ApiResponse.ok(tradeTestAdminService.confirmBind(req));
    }

    @PostMapping("/bind/query")
    public ApiResponse<TradeTestAdminService.OperationResult> queryBind(
            @RequestBody TradeTestAdminService.QueryBindRequest req) {
        return ApiResponse.ok(tradeTestAdminService.queryBind(req));
    }

    @PostMapping("/bind/unbind")
    public ApiResponse<TradeTestAdminService.OperationResult> unbindCard(
            @RequestBody TradeTestAdminService.UnbindCardRequest req) {
        return ApiResponse.ok(tradeTestAdminService.unbindCard(req));
    }

    @PostMapping("/bind/callback")
    public ApiResponse<TradeTestAdminService.CallbackResult> handleBindCallback(
            @RequestBody TradeTestAdminService.CallbackTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.handleBindCallback(req));
    }

    @PostMapping("/pay/initiate")
    public ApiResponse<TradeTestAdminService.OperationResult> initiatePay(
            @RequestBody TradeTestAdminService.PayTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.initiatePay(req));
    }

    @PostMapping("/pay/confirm")
    public ApiResponse<TradeTestAdminService.OperationResult> confirmPay(
            @RequestBody TradeTestAdminService.ConfirmPayRequest req) {
        return ApiResponse.ok(tradeTestAdminService.confirmPay(req));
    }

    @PostMapping("/pay/cancel")
    public ApiResponse<TradeTestAdminService.OperationResult> cancelPay(
            @RequestBody TradeTestAdminService.CancelPayRequest req) {
        return ApiResponse.ok(tradeTestAdminService.cancelPay(req));
    }

    @PostMapping("/pay/query")
    public ApiResponse<TradeTestAdminService.OperationResult> queryPay(
            @RequestBody TradeTestAdminService.QueryPayRequest req) {
        return ApiResponse.ok(tradeTestAdminService.queryPay(req));
    }

    @PostMapping("/pay/callback")
    public ApiResponse<TradeTestAdminService.CallbackResult> handlePayCallback(
            @RequestBody TradeTestAdminService.CallbackTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.handlePayCallback(req));
    }

    @PostMapping("/payout/initiate")
    public ApiResponse<TradeTestAdminService.OperationResult> initiatePayout(
            @RequestBody TradeTestAdminService.PayoutTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.initiatePayout(req));
    }

    @PostMapping("/payout/card/create")
    public ApiResponse<TradeTestAdminService.OperationResult> createPayoutCard(
            @RequestBody TradeTestAdminService.CreatePayoutCardRequest req) {
        return ApiResponse.ok(tradeTestAdminService.createPayoutCard(req));
    }

    @PostMapping("/payout/query")
    public ApiResponse<TradeTestAdminService.OperationResult> queryPayout(
            @RequestBody TradeTestAdminService.QueryPayoutRequest req) {
        return ApiResponse.ok(tradeTestAdminService.queryPayout(req));
    }

    @PostMapping("/payout/callback")
    public ApiResponse<TradeTestAdminService.CallbackResult> handlePayoutCallback(
            @RequestBody TradeTestAdminService.CallbackTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.handlePayoutCallback(req));
    }

    @PostMapping("/refund/initiate")
    public ApiResponse<TradeTestAdminService.OperationResult> initiateRefund(
            @RequestBody TradeTestAdminService.RefundTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.initiateRefund(req));
    }

    @PostMapping("/refund/query")
    public ApiResponse<TradeTestAdminService.OperationResult> queryRefund(
            @RequestBody TradeTestAdminService.QueryRefundRequest req) {
        return ApiResponse.ok(tradeTestAdminService.queryRefund(req));
    }

    @PostMapping("/refund/callback")
    public ApiResponse<TradeTestAdminService.CallbackResult> handleRefundCallback(
            @RequestBody TradeTestAdminService.CallbackTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.handleRefundCallback(req));
    }

    @PostMapping("/merchant/balance")
    public ApiResponse<TradeTestAdminService.OperationResult> merchantBalance(
            @RequestBody TradeTestAdminService.MerchantBalanceTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.merchantBalance(req));
    }

    @PostMapping("/merchant/query")
    public ApiResponse<TradeTestAdminService.OperationResult> merchantQuery(
            @RequestBody TradeTestAdminService.MerchantQueryTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.merchantQuery(req));
    }

    @PostMapping("/merchant/recharge")
    public ApiResponse<TradeTestAdminService.OperationResult> merchantRecharge(
            @RequestBody TradeTestAdminService.MerchantRechargeTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.merchantRecharge(req));
    }

    @PostMapping("/merchant/transfer")
    public ApiResponse<TradeTestAdminService.OperationResult> merchantTransfer(
            @RequestBody TradeTestAdminService.MerchantTransferTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.merchantTransfer(req));
    }

    @PostMapping("/merchant/transfer-query")
    public ApiResponse<TradeTestAdminService.OperationResult> queryTransfer(
            @RequestBody TradeTestAdminService.MerchantTransferTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.queryMerchantTransfer(req));
    }

    @PostMapping("/merchant/withdraw")
    public ApiResponse<TradeTestAdminService.OperationResult> merchantWithdraw(
            @RequestBody TradeTestAdminService.MerchantWithdrawTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.merchantWithdraw(req));
    }

    @PostMapping("/merchant/register")
    public ApiResponse<TradeTestAdminService.OperationResult> merchantRegister(
            @RequestBody TradeTestAdminService.MerchantRegisterTestRequest req) {
        return ApiResponse.ok(tradeTestAdminService.merchantRegister(req));
    }
}
