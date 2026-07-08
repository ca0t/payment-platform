package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PChannelAdapterApiResponse;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PChannelAdapterApiMapper {
	PChannelAdapterApiResponse toPChannelAdapterApiResponse(PlatformChannelAdapterDO platformChannelAdapterDO);

	List<PChannelAdapterApiResponse> toPChannelAdapterApiResponseList(List<PlatformChannelAdapterDO> platformChannelAdapterDOList);
}
