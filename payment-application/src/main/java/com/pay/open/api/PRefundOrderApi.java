package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PRefundOrderApiMapper;
import com.pay.open.api.dto.request.PRefundOrderApiQueryCondition;
import com.pay.open.api.dto.response.PRefundOrderApiResponse;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.service.PlatformRefundOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PRefundOrderApi {
	private final PlatformRefundOrderService platformRefundOrderService;
	private final PRefundOrderApiMapper pRefundOrderApiMapper;

	public PRefundOrderApiResponse getByRefundNo(String refundNo) {
		return platformRefundOrderService.selectByRefundNo(normalize(refundNo))
				.map(pRefundOrderApiMapper::toPRefundOrderApiResponse)
				.orElse(null);
	}

	public PRefundOrderApiResponse getByChannelTraceNo(String channelTraceNo) {
		return platformRefundOrderService.selectByChannelTraceNo(normalize(channelTraceNo))
				.map(pRefundOrderApiMapper::toPRefundOrderApiResponse)
				.orElse(null);
	}

	public List<PRefundOrderApiResponse> getByPayNo(String payNo) {
		if (!StringUtils.hasText(payNo)) {
			return java.util.Collections.emptyList();
		}
		return pRefundOrderApiMapper.toPRefundOrderApiResponseList(platformRefundOrderService.selectByPayNo(payNo.trim()));
	}

	public List<PRefundOrderApiResponse> condition(PRefundOrderApiQueryCondition query) {
		LambdaQueryWrapper<PlatformRefundOrderDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getRefundNo()),
					PlatformRefundOrderDO::getRefundNo, query.getRefundNo().trim());
			wrapper.eq(StringUtils.hasText(query.getPayNo()),
					PlatformRefundOrderDO::getPayNo, query.getPayNo().trim());
			wrapper.eq(query.getRefundAmount() != null, PlatformRefundOrderDO::getRefundAmount, query.getRefundAmount());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformRefundOrderDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(query.getStatus() != null, PlatformRefundOrderDO::getStatus, query.getStatus());
			wrapper.eq(query.getAction() != null, PlatformRefundOrderDO::getAction, query.getAction());
			wrapper.eq(StringUtils.hasText(query.getChannelTraceNo()),
					PlatformRefundOrderDO::getChannelTraceNo, query.getChannelTraceNo().trim());
			wrapper.eq(StringUtils.hasText(query.getRefundReason()),
					PlatformRefundOrderDO::getRefundReason, query.getRefundReason().trim());
			wrapper.eq(query.getCreatedAt() != null, PlatformRefundOrderDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformRefundOrderDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC");
		return pRefundOrderApiMapper.toPRefundOrderApiResponseList(platformRefundOrderService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
