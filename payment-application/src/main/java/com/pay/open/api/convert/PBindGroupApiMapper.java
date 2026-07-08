package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PBindGroupApiResponse;
import com.pay.domain.entity.PlatformBindGroupDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PBindGroupApiMapper {
	PBindGroupApiResponse toPBindGroupApiResponse(PlatformBindGroupDO platformBindGroupDO);

	List<PBindGroupApiResponse> toPBindGroupApiResponseList(List<PlatformBindGroupDO> platformBindGroupDOList);
}
