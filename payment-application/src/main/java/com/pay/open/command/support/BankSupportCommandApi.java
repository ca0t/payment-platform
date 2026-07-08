package com.pay.open.command.support;


import com.pay.open.command.support.dto.request.ApiQueryBankSupportRequest;
import com.pay.open.command.support.dto.response.ApiQueryBankSupportResponse;

/**
 * BankSupportCommandApi
 *
 * @author wangyi.
 * @date 2026/6/27 09:21
 */


public interface BankSupportCommandApi {
	ApiQueryBankSupportResponse resolve(ApiQueryBankSupportRequest request);
}
