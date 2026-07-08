package com.pay.open.command.merchant;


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

/**
 * AccountCommandApi
 *
 * @author wangyi.
 * @date 2026/5/11 18:59
 */


public interface MerchantCommandApi {

	ApiMerchantQueryInfoResponse queryInfo(ApiMerchantQueryInfoRequest request);

	ApiMerchantQueryBalanceResponse queryBalance(ApiMerchantQueryBalanceRequest request);

	ApiMerchantRechargeResponse recharge(ApiMerchantRechargeRequest request);

	ApiMerchantTransferResponse transfer(ApiMerchantTransferRequest request);

	ApiMerchantWithdrawResponse withdraw(ApiMerchantWithdrawRequest request);

	ApiMerchantQueryTransferResponse queryTransfer(ApiMerchantQueryTransferRequest request);
}
