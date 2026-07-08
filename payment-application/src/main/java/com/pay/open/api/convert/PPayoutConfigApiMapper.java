package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PPayoutConfigApiResponse;
import com.pay.domain.entity.PlatformPayoutConfigDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PPayoutConfigApiMapper {
	PPayoutConfigApiResponse toPPayoutConfigApiResponse(PlatformPayoutConfigDO platformPayoutConfigDO);

	List<PPayoutConfigApiResponse> toPPayoutConfigApiResponseList(List<PlatformPayoutConfigDO> platformPayoutConfigDOList);
}
