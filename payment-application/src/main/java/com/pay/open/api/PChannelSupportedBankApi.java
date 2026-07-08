package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PChannelSupportedBankApiMapper;
import com.pay.open.api.dto.request.PChannelSupportedBankApiQueryCondition;
import com.pay.open.api.dto.response.PChannelSupportedBankApiResponse;
import com.pay.domain.entity.PlatformChannelSupportedBankDO;
import com.pay.service.PlatformChannelSupportedBankService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PChannelSupportedBankApi {
	private final PlatformChannelSupportedBankService platformChannelSupportedBankService;
	private final PChannelSupportedBankApiMapper pChannelSupportedBankApiMapper;

	public List<PChannelSupportedBankApiResponse> getByChannelCode(String channelCode) {
		if (!StringUtils.hasText(channelCode)) {
			return java.util.Collections.emptyList();
		}
		return pChannelSupportedBankApiMapper.toPChannelSupportedBankApiResponseList(
				platformChannelSupportedBankService.selectByChannelCode(channelCode.trim()));
	}

	public PChannelSupportedBankApiResponse getByChannelCodeAndBankCode(String channelCode, String bankCode) {
		return platformChannelSupportedBankService.selectByChannelCodeAndBankCode(normalize(channelCode), normalize(bankCode))
				.map(pChannelSupportedBankApiMapper::toPChannelSupportedBankApiResponse)
				.orElse(null);
	}

	public List<PChannelSupportedBankApiResponse> condition(PChannelSupportedBankApiQueryCondition query) {
		LambdaQueryWrapper<PlatformChannelSupportedBankDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(query.getId() != null, PlatformChannelSupportedBankDO::getId, query.getId());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformChannelSupportedBankDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(StringUtils.hasText(query.getBankName()),
					PlatformChannelSupportedBankDO::getBankName, query.getBankName().trim());
			wrapper.eq(StringUtils.hasText(query.getBankCode()),
					PlatformChannelSupportedBankDO::getBankCode, query.getBankCode().trim());
			wrapper.eq(StringUtils.hasText(query.getBankShortName()),
					PlatformChannelSupportedBankDO::getBankShortName, query.getBankShortName().trim());
			wrapper.eq(StringUtils.hasText(query.getSupportType()),
					PlatformChannelSupportedBankDO::getSupportType, query.getSupportType().trim());
			wrapper.eq(query.getStatus() != null, PlatformChannelSupportedBankDO::getStatus, query.getStatus());
			wrapper.eq(StringUtils.hasText(query.getRemark()),
					PlatformChannelSupportedBankDO::getRemark, query.getRemark().trim());
			wrapper.eq(StringUtils.hasText(query.getUpdatedBy()),
					PlatformChannelSupportedBankDO::getUpdatedBy, query.getUpdatedBy().trim());
			wrapper.eq(query.getCreatedAt() != null, PlatformChannelSupportedBankDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformChannelSupportedBankDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC, id ASC");
		return pChannelSupportedBankApiMapper.toPChannelSupportedBankApiResponseList(
				platformChannelSupportedBankService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
