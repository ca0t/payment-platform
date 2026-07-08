package com.pay.open.command.support.impl;


import com.pay.open.command.support.BankSupportCommandApi;
import com.pay.open.command.support.convert.BankSupportApiMapper;
import com.pay.open.command.support.dto.request.ApiQueryBankSupportRequest;
import com.pay.open.command.support.dto.response.ApiQueryBankSupportResponse;
import com.pay.service.bind.PlatformBankCardSupportService;
import com.pay.service.bind.command.ResolvedBankSupport;
import com.pay.service.bind.result.VerifyBindCmd;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * BankSupportCommandApiImpl
 *
 * @author wangyi.
 * @date 2026/6/27 09:22
 */

@Service
@RequiredArgsConstructor
public class BankSupportCommandApiImpl implements BankSupportCommandApi {
	private final PlatformBankCardSupportService platformBankCardSupportService;
	private final BankSupportApiMapper bankSupportApiMapper;

	@Override
	public ApiQueryBankSupportResponse resolve(ApiQueryBankSupportRequest request) {
		ResolvedBankSupport resolve = platformBankCardSupportService.resolve(VerifyBindCmd.builder()
				.channelCode(request.getChannelCode())
				.bankCardNo(request.getBankCardNo())
				.bankName(request.getBankName())
				.bankBranchName(request.getBankBranchName())
				.bankShortName(request.getBankShortName())
				.build());

		return bankSupportApiMapper.toApiQueryBankSupportResponse(resolve);
	}
}
