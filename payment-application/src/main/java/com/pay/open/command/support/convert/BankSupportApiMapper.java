package com.pay.open.command.support.convert;


import com.pay.open.command.support.dto.response.ApiQueryBankSupportResponse;
import com.pay.service.bind.command.ResolvedBankSupport;
import org.mapstruct.Mapper;

/**
 * BankSupportApiMapper
 *
 * @author wangyi.
 * @date 2026/6/27 09:33
 */


@Mapper(componentModel = "spring")
public interface BankSupportApiMapper {
	ApiQueryBankSupportResponse toApiQueryBankSupportResponse(ResolvedBankSupport resolve);
}
