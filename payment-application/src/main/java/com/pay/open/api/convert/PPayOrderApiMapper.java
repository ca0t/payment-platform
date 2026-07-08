package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PPayOrderApiResponse;
import com.pay.domain.entity.PlatformPayOrderDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PPayOrderApiMapper {
	PPayOrderApiResponse toPPayOrderApiResponse(PlatformPayOrderDO platformPayOrderDO);

	List<PPayOrderApiResponse> toPPayOrderApiResponseList(List<PlatformPayOrderDO> platformPayOrderDOList);
}
