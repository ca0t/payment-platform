package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PDeductRuleConfigApiMapper;
import com.pay.open.api.dto.request.PDeductRuleConfigApiQueryCondition;
import com.pay.open.api.dto.response.PDeductRuleConfigApiResponse;
import com.pay.domain.entity.PlatformDeductRuleConfigDO;
import com.pay.service.PlatformDeductRuleConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PDeductRuleConfigApi {
	private final PlatformDeductRuleConfigService platformDeductRuleConfigService;
	private final PDeductRuleConfigApiMapper pDeductRuleConfigApiMapper;

	public List<PDeductRuleConfigApiResponse> all() {
		return pDeductRuleConfigApiMapper.toPDeductRuleConfigApiResponseList(
				platformDeductRuleConfigService.selectAllOrderByChannelCode());
	}

	public PDeductRuleConfigApiResponse getByChannelCode(String channelCode) {
		return platformDeductRuleConfigService.selectByChannelCode(normalize(channelCode))
				.map(pDeductRuleConfigApiMapper::toPDeductRuleConfigApiResponse)
				.orElse(null);
	}

	public List<PDeductRuleConfigApiResponse> condition(PDeductRuleConfigApiQueryCondition query) {
		LambdaQueryWrapper<PlatformDeductRuleConfigDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformDeductRuleConfigDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(query.getDailyLimit() != null, PlatformDeductRuleConfigDO::getDailyLimit, query.getDailyLimit());
			wrapper.eq(query.getDailyFailLimit() != null,
					PlatformDeductRuleConfigDO::getDailyFailLimit, query.getDailyFailLimit());
			wrapper.eq(query.getMonthlyLimit() != null, PlatformDeductRuleConfigDO::getMonthlyLimit, query.getMonthlyLimit());
			wrapper.eq(query.getMonthlyFailLimit() != null,
					PlatformDeductRuleConfigDO::getMonthlyFailLimit, query.getMonthlyFailLimit());
			wrapper.eq(query.getSupportForceDeduct() != null,
					PlatformDeductRuleConfigDO::getSupportForceDeduct, query.getSupportForceDeduct());
			wrapper.eq(StringUtils.hasText(query.getUpdatedBy()),
					PlatformDeductRuleConfigDO::getUpdatedBy, query.getUpdatedBy().trim());
			wrapper.eq(query.getUpdatedAt() != null, PlatformDeductRuleConfigDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY channel_code ASC, updated_at DESC");
		return pDeductRuleConfigApiMapper.toPDeductRuleConfigApiResponseList(
				platformDeductRuleConfigService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
