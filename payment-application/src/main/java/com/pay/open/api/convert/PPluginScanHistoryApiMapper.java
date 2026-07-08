package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PPluginScanHistoryApiResponse;
import com.pay.domain.entity.PlatformPluginScanHistoryDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PPluginScanHistoryApiMapper {
	PPluginScanHistoryApiResponse toPPluginScanHistoryApiResponse(PlatformPluginScanHistoryDO platformPluginScanHistoryDO);

	List<PPluginScanHistoryApiResponse> toPPluginScanHistoryApiResponseList(List<PlatformPluginScanHistoryDO> platformPluginScanHistoryDOList);
}
