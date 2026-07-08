package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PBillRouteConfigApiMapper;
import com.pay.open.api.dto.request.PBillRouteConfigApiQueryCondition;
import com.pay.open.api.dto.response.PBillRouteConfigApiResponse;
import com.pay.domain.entity.PlatformBillRouteConfigDO;
import com.pay.service.PlatformBillRouteConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PBillRouteConfigApi {
	private final PlatformBillRouteConfigService platformBillRouteConfigService;
	private final PBillRouteConfigApiMapper pBillRouteConfigApiMapper;

	public List<PBillRouteConfigApiResponse> all(){
		return pBillRouteConfigApiMapper.toPBillRouteConfigApiResponseList(platformBillRouteConfigService.selectAllOrderByBillType());
	}

	public List<PBillRouteConfigApiResponse> getByBillType(String type) {
		return pBillRouteConfigApiMapper.toPBillRouteConfigApiResponseList(platformBillRouteConfigService.selectByBillType(type));
	}

	public List<PBillRouteConfigApiResponse> condition(PBillRouteConfigApiQueryCondition query) {
		LambdaQueryWrapper<PlatformBillRouteConfigDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(query.getId() != null, PlatformBillRouteConfigDO::getId,query.getId());
			wrapper.eq(query.getBillType() != null, PlatformBillRouteConfigDO::getBillType, query.getBillType());
			wrapper.eq(query.getBillTypeDesc() != null, PlatformBillRouteConfigDO::getBillTypeDesc, query.getBillTypeDesc());
			wrapper.eq(query.getChannelCode() != null, PlatformBillRouteConfigDO::getChannelCode, query.getChannelCode());
			wrapper.eq(query.getSort() != null, PlatformBillRouteConfigDO::getSort, query.getSort());
			wrapper.eq(query.getUpdatedBy() != null, PlatformBillRouteConfigDO::getUpdatedBy, query.getUpdatedBy());
			wrapper.eq(query.getUpdatedAt() != null, PlatformBillRouteConfigDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC");

		return pBillRouteConfigApiMapper.toPBillRouteConfigApiResponseList(
				platformBillRouteConfigService.list(wrapper));
	}
}
