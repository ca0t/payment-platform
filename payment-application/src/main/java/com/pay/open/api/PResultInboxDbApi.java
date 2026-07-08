package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PResultInboxDbApiMapper;
import com.pay.open.api.dto.request.PResultInboxDbApiQueryCondition;
import com.pay.open.api.dto.response.PResultInboxDbApiResponse;
import com.pay.domain.entity.PlatformResultInboxDO;
import com.pay.service.PlatformResultInboxDbService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PResultInboxDbApi {
	private final PlatformResultInboxDbService platformResultInboxDbService;
	private final PResultInboxDbApiMapper pResultInboxDbApiMapper;

	public PResultInboxDbApiResponse getByEventId(String eventId) {
		PlatformResultInboxDO inbox = platformResultInboxDbService.getById(normalize(eventId));
		return inbox == null ? null : pResultInboxDbApiMapper.toPResultInboxDbApiResponse(inbox);
	}

	public List<PResultInboxDbApiResponse> getByBizNo(String bizNo) {
		LambdaQueryWrapper<PlatformResultInboxDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(StringUtils.hasText(bizNo), PlatformResultInboxDO::getBizNo, normalize(bizNo))
				.last("ORDER BY updated_at DESC, created_at DESC");
		return pResultInboxDbApiMapper.toPResultInboxDbApiResponseList(platformResultInboxDbService.list(wrapper));
	}

	public List<PResultInboxDbApiResponse> condition(PResultInboxDbApiQueryCondition query) {
		LambdaQueryWrapper<PlatformResultInboxDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getEventId()),
					PlatformResultInboxDO::getEventId, query.getEventId().trim());
			wrapper.eq(query.getSourceType() != null, PlatformResultInboxDO::getSourceType, query.getSourceType());
			wrapper.eq(StringUtils.hasText(query.getSourceKey()),
					PlatformResultInboxDO::getSourceKey, query.getSourceKey().trim());
			wrapper.eq(StringUtils.hasText(query.getSourceRef()),
					PlatformResultInboxDO::getSourceRef, query.getSourceRef().trim());
			wrapper.eq(query.getOpType() != null, PlatformResultInboxDO::getOpType, query.getOpType());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformResultInboxDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(StringUtils.hasText(query.getChannelTraceNo()),
					PlatformResultInboxDO::getChannelTraceNo, query.getChannelTraceNo().trim());
			wrapper.eq(StringUtils.hasText(query.getBizNo()), PlatformResultInboxDO::getBizNo, query.getBizNo().trim());
			wrapper.eq(query.getResultStatus() != null, PlatformResultInboxDO::getResultStatus, query.getResultStatus());
			wrapper.eq(StringUtils.hasText(query.getPayloadJson()),
					PlatformResultInboxDO::getPayloadJson, query.getPayloadJson().trim());
			wrapper.eq(StringUtils.hasText(query.getDedupeKey()),
					PlatformResultInboxDO::getDedupeKey, query.getDedupeKey().trim());
			wrapper.eq(query.getConsumeStatus() != null, PlatformResultInboxDO::getConsumeStatus, query.getConsumeStatus());
			wrapper.eq(query.getAvailableAt() != null, PlatformResultInboxDO::getAvailableAt, query.getAvailableAt());
			wrapper.eq(query.getRetryCount() != null, PlatformResultInboxDO::getRetryCount, query.getRetryCount());
			wrapper.eq(query.getMaxRetry() != null, PlatformResultInboxDO::getMaxRetry, query.getMaxRetry());
			wrapper.eq(StringUtils.hasText(query.getClaimedBy()),
					PlatformResultInboxDO::getClaimedBy, query.getClaimedBy().trim());
			wrapper.eq(query.getClaimUntil() != null, PlatformResultInboxDO::getClaimUntil, query.getClaimUntil());
			wrapper.eq(StringUtils.hasText(query.getLastError()),
					PlatformResultInboxDO::getLastError, query.getLastError().trim());
			wrapper.eq(query.getCreatedAt() != null, PlatformResultInboxDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformResultInboxDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC");
		return pResultInboxDbApiMapper.toPResultInboxDbApiResponseList(platformResultInboxDbService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
