package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PPayoutOrderApiMapper;
import com.pay.open.api.dto.request.PPayoutOrderApiQueryCondition;
import com.pay.open.api.dto.response.PPayoutOrderApiResponse;
import com.pay.domain.entity.PlatformPayoutOrderDO;
import com.pay.service.PlatformPayoutOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PPayoutOrderApi {
	private final PlatformPayoutOrderService platformPayoutOrderService;
	private final PPayoutOrderApiMapper pPayoutOrderApiMapper;

	public PPayoutOrderApiResponse getByPayoutNo(String payoutNo) {
		return platformPayoutOrderService.selectByPayoutNo(normalize(payoutNo))
				.map(pPayoutOrderApiMapper::toPPayoutOrderApiResponse)
				.orElse(null);
	}

	public PPayoutOrderApiResponse getByBizOrderNo(String bizOrderNo) {
		return platformPayoutOrderService.selectByBizOrderNo(normalize(bizOrderNo))
				.map(pPayoutOrderApiMapper::toPPayoutOrderApiResponse)
				.orElse(null);
	}

	public PPayoutOrderApiResponse getByChannelTraceNo(String channelTraceNo) {
		return platformPayoutOrderService.selectByChannelTraceNo(normalize(channelTraceNo))
				.map(pPayoutOrderApiMapper::toPPayoutOrderApiResponse)
				.orElse(null);
	}

	public List<PPayoutOrderApiResponse> condition(PPayoutOrderApiQueryCondition query) {
		LambdaQueryWrapper<PlatformPayoutOrderDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getPayoutNo()),
					PlatformPayoutOrderDO::getPayoutNo, query.getPayoutNo().trim());
			wrapper.eq(StringUtils.hasText(query.getBizOrderNo()),
					PlatformPayoutOrderDO::getBizOrderNo, query.getBizOrderNo().trim());
			wrapper.eq(query.getAttemptNo() != null, PlatformPayoutOrderDO::getAttemptNo, query.getAttemptNo());
			wrapper.eq(query.getUserId() != null, PlatformPayoutOrderDO::getUserId, query.getUserId());
			wrapper.eq(query.getBankCardId() != null, PlatformPayoutOrderDO::getBankCardId, query.getBankCardId());
			wrapper.eq(StringUtils.hasText(query.getBankCardNoEnc()),
					PlatformPayoutOrderDO::getBankCardNoEnc, query.getBankCardNoEnc().trim());
			wrapper.eq(query.getAmount() != null, PlatformPayoutOrderDO::getAmount, query.getAmount());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformPayoutOrderDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(query.getStatus() != null, PlatformPayoutOrderDO::getStatus, query.getStatus());
			wrapper.eq(StringUtils.hasText(query.getChannelTraceNo()),
					PlatformPayoutOrderDO::getChannelTraceNo, query.getChannelTraceNo().trim());
			wrapper.eq(query.getSettledAt() != null, PlatformPayoutOrderDO::getSettledAt, query.getSettledAt());
			wrapper.eq(StringUtils.hasText(query.getFailCode()),
					PlatformPayoutOrderDO::getFailCode, query.getFailCode().trim());
			wrapper.eq(StringUtils.hasText(query.getFailMsg()),
					PlatformPayoutOrderDO::getFailMsg, query.getFailMsg().trim());
			wrapper.eq(query.getCreatedAt() != null, PlatformPayoutOrderDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformPayoutOrderDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC");
		return pPayoutOrderApiMapper.toPPayoutOrderApiResponseList(platformPayoutOrderService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
