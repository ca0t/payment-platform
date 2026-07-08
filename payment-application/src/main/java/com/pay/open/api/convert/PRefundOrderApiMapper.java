package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PRefundOrderApiResponse;
import com.pay.domain.entity.PlatformRefundOrderDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PRefundOrderApiMapper {
	PRefundOrderApiResponse toPRefundOrderApiResponse(PlatformRefundOrderDO platformRefundOrderDO);

	List<PRefundOrderApiResponse> toPRefundOrderApiResponseList(List<PlatformRefundOrderDO> platformRefundOrderDOList);
}
