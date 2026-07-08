package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PBindOrderApiMapper;
import com.pay.open.api.dto.request.PBindOrderApiQueryCondition;
import com.pay.open.api.dto.response.PBindOrderApiResponse;
import com.pay.domain.entity.PlatformBindOrderDO;
import com.pay.service.PlatformBindOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PBindOrderApi {
	private final PlatformBindOrderService platformBindOrderService;
	private final PBindOrderApiMapper pBindOrderApiMapper;

	public PBindOrderApiResponse getByBindOrderNo(String bindOrderNo) {
		return platformBindOrderService.selectByBindOrderNo(normalize(bindOrderNo))
				.map(pBindOrderApiMapper::toPBindOrderApiResponse)
				.orElse(null);
	}

	public PBindOrderApiResponse getByChannelTraceNo(String channelTraceNo) {
		return platformBindOrderService.selectByChannelTraceNo(normalize(channelTraceNo))
				.map(pBindOrderApiMapper::toPBindOrderApiResponse)
				.orElse(null);
	}

	public List<PBindOrderApiResponse> getByGroupNo(String groupNo) {
		if (!StringUtils.hasText(groupNo)) {
			return java.util.Collections.emptyList();
		}
		return pBindOrderApiMapper.toPBindOrderApiResponseList(
				platformBindOrderService.selectByGroupNoOrderByRouteIndex(groupNo.trim()));
	}

	public List<PBindOrderApiResponse> condition(PBindOrderApiQueryCondition query) {
		LambdaQueryWrapper<PlatformBindOrderDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getBindOrderNo()),
					PlatformBindOrderDO::getBindOrderNo, query.getBindOrderNo().trim());
			wrapper.eq(query.getUserId() != null, PlatformBindOrderDO::getUserId, query.getUserId());
			wrapper.eq(StringUtils.hasText(query.getGroupNo()),
					PlatformBindOrderDO::getGroupNo, query.getGroupNo().trim());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformBindOrderDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(query.getBindMode() != null, PlatformBindOrderDO::getBindMode, query.getBindMode());
			wrapper.eq(query.getRouteIndex() != null, PlatformBindOrderDO::getRouteIndex, query.getRouteIndex());
			wrapper.eq(query.getStatus() != null, PlatformBindOrderDO::getStatus, query.getStatus());
			wrapper.eq(query.getAction() != null, PlatformBindOrderDO::getAction, query.getAction());
			wrapper.eq(StringUtils.hasText(query.getChannelTraceNo()),
					PlatformBindOrderDO::getChannelTraceNo, query.getChannelTraceNo().trim());
			wrapper.eq(StringUtils.hasText(query.getRedirectUrl()),
					PlatformBindOrderDO::getRedirectUrl, query.getRedirectUrl().trim());
			wrapper.eq(StringUtils.hasText(query.getSceneParams()),
					PlatformBindOrderDO::getSceneParams, query.getSceneParams().trim());
			wrapper.eq(StringUtils.hasText(query.getBankCardNoMask()),
					PlatformBindOrderDO::getBankCardNoMask, query.getBankCardNoMask().trim());
			wrapper.eq(StringUtils.hasText(query.getCardType()),
					PlatformBindOrderDO::getCardType, query.getCardType().trim());
			wrapper.eq(StringUtils.hasText(query.getAuthCode()),
					PlatformBindOrderDO::getAuthCode, query.getAuthCode().trim());
			wrapper.eq(StringUtils.hasText(query.getFailReason()),
					PlatformBindOrderDO::getFailReason, query.getFailReason().trim());
			wrapper.eq(query.getCreatedAt() != null, PlatformBindOrderDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformBindOrderDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC");
		return pBindOrderApiMapper.toPBindOrderApiResponseList(platformBindOrderService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
