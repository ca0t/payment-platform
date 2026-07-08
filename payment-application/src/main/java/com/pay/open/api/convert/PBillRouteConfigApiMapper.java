package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PBillRouteConfigApiResponse;
import com.pay.domain.entity.PlatformBillRouteConfigDO;
import org.mapstruct.Mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Mapper(componentModel ="spring")
public interface PBillRouteConfigApiMapper{
	default List<PBillRouteConfigApiResponse> toPBillRouteConfigApiResponseList(List<PlatformBillRouteConfigDO> platformBillRouteConfigDOS) {
		if (platformBillRouteConfigDOS == null || platformBillRouteConfigDOS.isEmpty()) {
			return java.util.Collections.emptyList();
		}

		Map<String, List<PlatformBillRouteConfigDO>> grouped = platformBillRouteConfigDOS.stream()
				.collect(Collectors.groupingBy(PlatformBillRouteConfigDO::getBillType));

		return grouped.entrySet().stream()
				.sorted(Map.Entry.comparingByKey())
				.map(entry -> {
					List<PlatformBillRouteConfigDO> routes = entry.getValue();
					PlatformBillRouteConfigDO latest = routes.stream()
							.max(Comparator.comparing(PlatformBillRouteConfigDO::getUpdatedAt,
									Comparator.nullsLast(Comparator.naturalOrder())))
							.orElse(routes.get(0));

					return PBillRouteConfigApiResponse.builder()
							.id(latest.getId())
							.billType(entry.getKey())
							.billTypeDesc(latest.getBillTypeDesc())
							.channelCode(latest.getChannelCode())
							.sort(latest.getSort())
							.updatedBy(latest.getUpdatedBy())
							.updatedAt(latest.getUpdatedAt())
							.channelCodes(routes.stream()
									.map(PlatformBillRouteConfigDO::getChannelCode)
									.collect(Collectors.toList()))
							.build();
				})
				.collect(Collectors.toList());
	}
}
