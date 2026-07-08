package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PBindRouteConfigApiResponse;
import com.pay.domain.entity.PlatformBindRouteConfigDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PBindRouteConfigApiMapper {
	PBindRouteConfigApiResponse toPBindRouteConfigApiResponse(PlatformBindRouteConfigDO platformBindRouteConfigDO);

	List<PBindRouteConfigApiResponse> toPBindRouteConfigApiResponseList(List<PlatformBindRouteConfigDO> platformBindRouteConfigDOList);
}
