package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PChannelConfigApiResponse;
import com.pay.domain.entity.PlatformChannelConfigDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PChannelConfigApiMapper {
	PChannelConfigApiResponse toPChannelConfigApiResponse(PlatformChannelConfigDO platformChannelConfigDO);

	List<PChannelConfigApiResponse> toPChannelConfigApiResponseList(List<PlatformChannelConfigDO> platformChannelConfigDOList);
}
