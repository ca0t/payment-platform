package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PBindOrderApiResponse;
import com.pay.domain.entity.PlatformBindOrderDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PBindOrderApiMapper {
	PBindOrderApiResponse toPBindOrderApiResponse(PlatformBindOrderDO platformBindOrderDO);

	List<PBindOrderApiResponse> toPBindOrderApiResponseList(List<PlatformBindOrderDO> platformBindOrderDOList);
}
