package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PResultInboxDbApiResponse;
import com.pay.domain.entity.PlatformResultInboxDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PResultInboxDbApiMapper {
	PResultInboxDbApiResponse toPResultInboxDbApiResponse(PlatformResultInboxDO platformResultInboxDO);

	List<PResultInboxDbApiResponse> toPResultInboxDbApiResponseList(List<PlatformResultInboxDO> platformResultInboxDOList);
}
