package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PBindCardApiMapper;
import com.pay.open.api.dto.request.PBindCardApiQueryCondition;
import com.pay.open.api.dto.response.PBindCardApiResponse;
import com.pay.domain.entity.PlatformBindCardDO;
import com.pay.domain.enums.status.CardStatus;
import com.pay.service.PlatformBindCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PBindCardApi {
	private final PlatformBindCardService platformBindCardService;
	private final PBindCardApiMapper pBindCardApiMapper;

	public PBindCardApiResponse getById(Long id) {
		return platformBindCardService.selectByIdAndUserId(id, null)
				.map(pBindCardApiMapper::toPBindCardApiResponse)
				.orElse(null);
	}

	public List<PBindCardApiResponse> getByUserId(Long userId) {
		LambdaQueryWrapper<PlatformBindCardDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(userId != null, PlatformBindCardDO::getUserId, userId)
				.last("ORDER BY bound_at DESC, id DESC");
		return pBindCardApiMapper.toPBindCardApiResponseList(platformBindCardService.list(wrapper));
	}

	public List<PBindCardApiResponse> getByUserIdAndStatus(Long userId, CardStatus status) {
		if (userId == null || status == null) {
			return java.util.Collections.emptyList();
		}
		return pBindCardApiMapper.toPBindCardApiResponseList(
				platformBindCardService.selectByUserIdAndStatus(userId, status.name()));
	}

	public List<PBindCardApiResponse> getByUserIdAndChanneCode(Long userId, String channelCode) {
		LambdaQueryWrapper<PlatformBindCardDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(userId != null, PlatformBindCardDO::getUserId, userId)
				.eq(StringUtils.hasText(channelCode), PlatformBindCardDO::getChannelCode, channelCode == null ? null : channelCode.trim())
				.last("ORDER BY bound_at DESC, id DESC");
		return pBindCardApiMapper.toPBindCardApiResponseList(platformBindCardService.list(wrapper));
	}

	public List<PBindCardApiResponse> condition(PBindCardApiQueryCondition query) {
		LambdaQueryWrapper<PlatformBindCardDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(query.getId() != null, PlatformBindCardDO::getId, query.getId());
			wrapper.eq(query.getUserId() != null, PlatformBindCardDO::getUserId, query.getUserId());
			wrapper.eq(StringUtils.hasText(query.getBindGroupNo()),
					PlatformBindCardDO::getBindGroupNo, query.getBindGroupNo().trim());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformBindCardDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(StringUtils.hasText(query.getBindOrderNo()),
					PlatformBindCardDO::getBindOrderNo, query.getBindOrderNo().trim());
			wrapper.eq(StringUtils.hasText(query.getAuthCodeEnc()),
					PlatformBindCardDO::getAuthCodeEnc, query.getAuthCodeEnc().trim());
			wrapper.eq(StringUtils.hasText(query.getBankCardNoMask()),
					PlatformBindCardDO::getBankCardNoMask, query.getBankCardNoMask().trim());
			wrapper.eq(StringUtils.hasText(query.getUserName()),
					PlatformBindCardDO::getUserName, query.getUserName().trim());
			wrapper.eq(StringUtils.hasText(query.getMobile()),
					PlatformBindCardDO::getMobile, query.getMobile().trim());
			wrapper.eq(StringUtils.hasText(query.getBankName()),
					PlatformBindCardDO::getBankName, query.getBankName().trim());
			wrapper.eq(StringUtils.hasText(query.getCardType()),
					PlatformBindCardDO::getCardType, query.getCardType().trim());
			wrapper.eq(StringUtils.hasText(query.getPayTypeLabel()),
					PlatformBindCardDO::getPayTypeLabel, query.getPayTypeLabel().trim());
			wrapper.eq(query.getStatus() != null, PlatformBindCardDO::getStatus, query.getStatus());
			wrapper.eq(query.getBoundAt() != null, PlatformBindCardDO::getBoundAt, query.getBoundAt());
		}
		wrapper.last("ORDER BY bound_at DESC, id DESC");
		return pBindCardApiMapper.toPBindCardApiResponseList(platformBindCardService.list(wrapper));
	}
}
