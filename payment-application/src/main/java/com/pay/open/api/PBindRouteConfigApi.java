package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PBindRouteConfigApiMapper;
import com.pay.open.api.dto.request.PBindRouteConfigApiQueryCondition;
import com.pay.open.api.dto.response.PBindRouteConfigApiResponse;
import com.pay.domain.entity.PlatformBindRouteConfigDO;
import com.pay.service.PlatformBindRouteConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PBindRouteConfigApi {
	private final PlatformBindRouteConfigService platformBindRouteConfigService;
	private final PBindRouteConfigApiMapper pBindRouteConfigApiMapper;

	public List<PBindRouteConfigApiResponse> all() {
		return pBindRouteConfigApiMapper.toPBindRouteConfigApiResponseList(
				platformBindRouteConfigService.selectAllOrderBySort());
	}

	public PBindRouteConfigApiResponse getByChannelCode(String channelCode) {
		return platformBindRouteConfigService.selectByChannelCode(normalize(channelCode))
				.map(pBindRouteConfigApiMapper::toPBindRouteConfigApiResponse)
				.orElse(null);
	}

	public List<PBindRouteConfigApiResponse> condition(PBindRouteConfigApiQueryCondition query) {
		LambdaQueryWrapper<PlatformBindRouteConfigDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformBindRouteConfigDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(query.getStatus() != null, PlatformBindRouteConfigDO::getStatus, query.getStatus());
			wrapper.eq(query.getSort() != null, PlatformBindRouteConfigDO::getSort, query.getSort());
			wrapper.eq(StringUtils.hasText(query.getUpdatedBy()),
					PlatformBindRouteConfigDO::getUpdatedBy, query.getUpdatedBy().trim());
			wrapper.eq(query.getUpdatedAt() != null, PlatformBindRouteConfigDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY sort ASC, updated_at DESC");
		return pBindRouteConfigApiMapper.toPBindRouteConfigApiResponseList(
				platformBindRouteConfigService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
