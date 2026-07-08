package com.pay.open.api.convert;


import com.pay.open.api.dto.response.PChannelSupportedBankApiResponse;
import com.pay.domain.entity.PlatformChannelSupportedBankDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PChannelSupportedBankApiMapper {
	PChannelSupportedBankApiResponse toPChannelSupportedBankApiResponse(PlatformChannelSupportedBankDO platformChannelSupportedBankDO);

	List<PChannelSupportedBankApiResponse> toPChannelSupportedBankApiResponseList(List<PlatformChannelSupportedBankDO> platformChannelSupportedBankDOList);
}
