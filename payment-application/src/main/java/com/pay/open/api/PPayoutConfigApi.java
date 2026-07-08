package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PPayoutConfigApiMapper;
import com.pay.open.api.dto.request.PPayoutConfigApiQueryCondition;
import com.pay.open.api.dto.response.PPayoutConfigApiResponse;
import com.pay.domain.entity.PlatformPayoutConfigDO;
import com.pay.service.PlatformPayoutConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PPayoutConfigApi {
	private final PlatformPayoutConfigService platformPayoutConfigService;
	private final PPayoutConfigApiMapper pPayoutConfigApiMapper;

	public List<PPayoutConfigApiResponse> all() {
		LambdaQueryWrapper<PlatformPayoutConfigDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.last("ORDER BY updated_at DESC");
		return pPayoutConfigApiMapper.toPPayoutConfigApiResponseList(platformPayoutConfigService.list(wrapper));
	}

	public PPayoutConfigApiResponse getByKey(String configKey) {
		return platformPayoutConfigService.selectByKey(normalize(configKey))
				.map(pPayoutConfigApiMapper::toPPayoutConfigApiResponse)
				.orElse(null);
	}

	public PPayoutConfigApiResponse getPayoutChannel() {
		return getByKey("GLOBAL_PAYOUT");
	}

	public List<PPayoutConfigApiResponse> condition(PPayoutConfigApiQueryCondition query) {
		LambdaQueryWrapper<PlatformPayoutConfigDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getConfigKey()),
					PlatformPayoutConfigDO::getConfigKey, query.getConfigKey().trim());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformPayoutConfigDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(StringUtils.hasText(query.getUpdatedBy()),
					PlatformPayoutConfigDO::getUpdatedBy, query.getUpdatedBy().trim());
			wrapper.eq(query.getUpdatedAt() != null, PlatformPayoutConfigDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC");
		return pPayoutConfigApiMapper.toPPayoutConfigApiResponseList(platformPayoutConfigService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
