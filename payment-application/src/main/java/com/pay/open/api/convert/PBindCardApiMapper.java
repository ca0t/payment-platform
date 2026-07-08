package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PBindCardApiResponse;
import com.pay.domain.entity.PlatformBindCardDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PBindCardApiMapper {
	PBindCardApiResponse toPBindCardApiResponse(PlatformBindCardDO platformBindCardDO);

	List<PBindCardApiResponse> toPBindCardApiResponseList(List<PlatformBindCardDO> platformBindCardDOList);
}
