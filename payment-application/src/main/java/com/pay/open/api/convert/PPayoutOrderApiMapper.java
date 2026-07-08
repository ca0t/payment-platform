package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PPayoutOrderApiResponse;
import com.pay.domain.entity.PlatformPayoutOrderDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PPayoutOrderApiMapper {
	PPayoutOrderApiResponse toPPayoutOrderApiResponse(PlatformPayoutOrderDO platformPayoutOrderDO);

	List<PPayoutOrderApiResponse> toPPayoutOrderApiResponseList(List<PlatformPayoutOrderDO> platformPayoutOrderDOList);
}
