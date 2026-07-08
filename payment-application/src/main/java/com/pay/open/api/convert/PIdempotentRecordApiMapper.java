package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PIdempotentRecordApiResponse;
import com.pay.domain.entity.PlatformIdempotentRecordDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PIdempotentRecordApiMapper {
	PIdempotentRecordApiResponse toPIdempotentRecordApiResponse(PlatformIdempotentRecordDO platformIdempotentRecordDO);

	List<PIdempotentRecordApiResponse> toPIdempotentRecordApiResponseList(List<PlatformIdempotentRecordDO> platformIdempotentRecordDOList);
}
