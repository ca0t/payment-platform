package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PBindGroupApiMapper;
import com.pay.open.api.dto.request.PBindGroupApiQueryCondition;
import com.pay.open.api.dto.response.PBindGroupApiResponse;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformBindGroupDO;
import com.pay.service.PlatformBindGroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PBindGroupApi {
	private final PlatformBindGroupService platformBindGroupService;
	private final PBindGroupApiMapper pBindGroupApiMapper;

	public PBindGroupApiResponse getByGroupNo(String groupNo) {
		return platformBindGroupService.selectByGroupNo(groupNo)
				.map(pBindGroupApiMapper::toPBindGroupApiResponse)
				.orElse(null);
	}

	public List<PBindGroupApiResponse> getByUserId(Long userId) {
		LambdaQueryWrapper<PlatformBindGroupDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(userId != null, PlatformBindGroupDO::getUserId, userId)
				.last("ORDER BY updated_at DESC, created_at DESC");
		return pBindGroupApiMapper.toPBindGroupApiResponseList(platformBindGroupService.list(wrapper));
	}

	public List<PBindGroupApiResponse> getByUserIdAndStatus(Long userId, ChannelResult.Status status) {
		LambdaQueryWrapper<PlatformBindGroupDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(userId != null, PlatformBindGroupDO::getUserId, userId)
				.eq(status != null, PlatformBindGroupDO::getStatus, status)
				.last("ORDER BY updated_at DESC, created_at DESC");
		return pBindGroupApiMapper.toPBindGroupApiResponseList(platformBindGroupService.list(wrapper));
	}

	public List<PBindGroupApiResponse> getByUserIdAndChanneCode(Long userId, String channelCode) {
		String normalizedChannelCode = normalize(channelCode);
		LambdaQueryWrapper<PlatformBindGroupDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(userId != null, PlatformBindGroupDO::getUserId, userId)
				.eq(normalizedChannelCode != null, PlatformBindGroupDO::getCurrentChannelCode, normalizedChannelCode)
				.last("ORDER BY updated_at DESC, created_at DESC");
		return pBindGroupApiMapper.toPBindGroupApiResponseList(platformBindGroupService.list(wrapper));
	}

	public List<PBindGroupApiResponse> condition(PBindGroupApiQueryCondition query) {
		LambdaQueryWrapper<PlatformBindGroupDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			String groupNo = normalize(query.getGroupNo());
			String bankCardNoEnc = normalize(query.getBankCardNoEnc());
			String bankCardNoMask = normalize(query.getBankCardNoMask());
			String bankName = normalize(query.getBankName());
			String bankShortName = normalize(query.getBankShortName());
			String bankCodeSnapshot = normalize(query.getBankCodeSnapshot());
			String mobile = normalize(query.getMobile());
			String userName = normalize(query.getUserName());
			String idCardNoEnc = normalize(query.getIdCardNoEnc());
			String cardType = normalize(query.getCardType());
			String changeGroupNo = normalize(query.getChangeGroupNo());
			String routeSnapshot = normalize(query.getRouteSnapshot());
			String currentBindOrderNo = normalize(query.getCurrentBindOrderNo());
			String currentChannelCode = normalize(query.getCurrentChannelCode());
			String failReason = normalize(query.getFailReason());
			wrapper.eq(groupNo != null, PlatformBindGroupDO::getGroupNo, groupNo);
			wrapper.eq(query.getUserId() != null, PlatformBindGroupDO::getUserId, query.getUserId());
			wrapper.eq(bankCardNoEnc != null, PlatformBindGroupDO::getBankCardNoEnc, bankCardNoEnc);
			wrapper.eq(bankCardNoMask != null, PlatformBindGroupDO::getBankCardNoMask, bankCardNoMask);
			wrapper.eq(bankName != null, PlatformBindGroupDO::getBankName, bankName);
			wrapper.eq(bankShortName != null, PlatformBindGroupDO::getBankShortName, bankShortName);
			wrapper.eq(bankCodeSnapshot != null, PlatformBindGroupDO::getBankCodeSnapshot, bankCodeSnapshot);
			wrapper.eq(mobile != null, PlatformBindGroupDO::getMobile, mobile);
			wrapper.eq(userName != null, PlatformBindGroupDO::getUserName, userName);
			wrapper.eq(idCardNoEnc != null, PlatformBindGroupDO::getIdCardNoEnc, idCardNoEnc);
			wrapper.eq(cardType != null, PlatformBindGroupDO::getCardType, cardType);
			wrapper.eq(changeGroupNo != null, PlatformBindGroupDO::getChangeGroupNo, changeGroupNo);
			wrapper.eq(routeSnapshot != null, PlatformBindGroupDO::getRouteSnapshot, routeSnapshot);
			wrapper.eq(query.getTotalChannels() != null,
					PlatformBindGroupDO::getTotalChannels, query.getTotalChannels());
			wrapper.eq(query.getTriedChannels() != null,
					PlatformBindGroupDO::getTriedChannels, query.getTriedChannels());
			wrapper.eq(query.getSuccessChannels() != null,
					PlatformBindGroupDO::getSuccessChannels, query.getSuccessChannels());
			wrapper.eq(currentBindOrderNo != null, PlatformBindGroupDO::getCurrentBindOrderNo, currentBindOrderNo);
			wrapper.eq(currentChannelCode != null, PlatformBindGroupDO::getCurrentChannelCode, currentChannelCode);
			wrapper.eq(query.getStatus() != null, PlatformBindGroupDO::getStatus, query.getStatus());
			wrapper.eq(failReason != null, PlatformBindGroupDO::getFailReason, failReason);
			wrapper.eq(query.getCreatedAt() != null, PlatformBindGroupDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformBindGroupDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC");
		return pBindGroupApiMapper.toPBindGroupApiResponseList(platformBindGroupService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
