package com.pay.open.api.convert;

import com.pay.open.api.dto.response.POpLogApiResponse;
import com.pay.domain.entity.PlatformOpLogDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface POpLogApiMapper {
	POpLogApiResponse toPOpLogApiResponse(PlatformOpLogDO platformOpLogDO);

	List<POpLogApiResponse> toPOpLogApiResponseList(List<PlatformOpLogDO> platformOpLogDOList);
}
