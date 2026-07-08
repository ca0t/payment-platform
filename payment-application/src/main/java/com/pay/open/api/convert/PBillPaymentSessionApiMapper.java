package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PBillPaymentSessionApiResponse;
import com.pay.domain.entity.PlatformBillPaymentSessionDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel ="spring")
public interface PBillPaymentSessionApiMapper{
	PBillPaymentSessionApiResponse toPBillPaymentSessionApiResponse(PlatformBillPaymentSessionDO platformBillPaymentSessionDO);

	List<PBillPaymentSessionApiResponse> toPBillPaymentSessionApiResponseList(List<PlatformBillPaymentSessionDO> platformBillPaymentSessionDOList);
}
