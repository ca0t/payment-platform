package com.pay.open.command.merchant.convert;


import com.pay.channel.merchant.result.MerchantInfoResult;
import com.pay.open.command.merchant.dto.info.ApiMerchantQueryInfoResponse;
import com.pay.channel.merchant.result.MerchantBalanceResult;
import com.pay.open.command.merchant.dto.balance.ApiMerchantQueryBalanceResponse;
import org.mapstruct.Mapper;

/**
 * AccountApiMapper
 *
 * @author wangyi.
 * @date 2026/5/11 19:02
 */


@Mapper(componentModel = "spring")
public interface MerchantApiMapper {
	ApiMerchantQueryBalanceResponse toApiMerchantBalanceResponse(MerchantBalanceResult query);

	ApiMerchantQueryInfoResponse toApiMerchantQueryInfoResponse(MerchantInfoResult info1);

	ApiMerchantQueryBalanceResponse toApiMerchantQueryBalanceResponse(MerchantBalanceResult balance);
}
