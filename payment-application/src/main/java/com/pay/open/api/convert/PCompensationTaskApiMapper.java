package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PCompensationTaskApiResponse;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PCompensationTaskApiMapper {
	PCompensationTaskApiResponse toPCompensationTaskApiResponse(PlatformCompensationTaskDO platformCompensationTaskDO);

	List<PCompensationTaskApiResponse> toPCompensationTaskApiResponseList(List<PlatformCompensationTaskDO> platformCompensationTaskDOList);
}
