package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PChannelConfigApiMapper;
import com.pay.open.api.dto.request.PChannelConfigApiQueryCondition;
import com.pay.open.api.dto.response.PChannelConfigApiResponse;
import com.pay.domain.entity.PlatformChannelConfigDO;
import com.pay.service.PlatformChannelConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PChannelConfigApi {
	private final PlatformChannelConfigService platformChannelConfigService;
	private final PChannelConfigApiMapper pChannelConfigApiMapper;

	public List<PChannelConfigApiResponse> all() {
		LambdaQueryWrapper<PlatformChannelConfigDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.last("ORDER BY updated_at DESC");
		return pChannelConfigApiMapper.toPChannelConfigApiResponseList(platformChannelConfigService.list(wrapper));
	}

	public PChannelConfigApiResponse getByChannelCode(String channelCode) {
		return platformChannelConfigService.selectByChannelCode(normalize(channelCode))
				.map(pChannelConfigApiMapper::toPChannelConfigApiResponse)
				.orElse(null);
	}

	public List<PChannelConfigApiResponse> getByAdapterType(String adapterType) {
		LambdaQueryWrapper<PlatformChannelConfigDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(StringUtils.hasText(adapterType), PlatformChannelConfigDO::getAdapterType, normalize(adapterType))
				.last("ORDER BY updated_at DESC");
		return pChannelConfigApiMapper.toPChannelConfigApiResponseList(platformChannelConfigService.list(wrapper));
	}

	public List<PChannelConfigApiResponse> condition(PChannelConfigApiQueryCondition query) {
		LambdaQueryWrapper<PlatformChannelConfigDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformChannelConfigDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(StringUtils.hasText(query.getChannelName()),
					PlatformChannelConfigDO::getChannelName, query.getChannelName().trim());
			wrapper.eq(StringUtils.hasText(query.getAdapterType()),
					PlatformChannelConfigDO::getAdapterType, query.getAdapterType().trim());
			wrapper.eq(StringUtils.hasText(query.getApiUrl()),
					PlatformChannelConfigDO::getApiUrl, query.getApiUrl().trim());
			wrapper.eq(StringUtils.hasText(query.getMerchantId()),
					PlatformChannelConfigDO::getMerchantId, query.getMerchantId().trim());
			wrapper.eq(StringUtils.hasText(query.getAppId()),
					PlatformChannelConfigDO::getAppId, query.getAppId().trim());
			wrapper.eq(StringUtils.hasText(query.getSignScheme()),
					PlatformChannelConfigDO::getSignScheme, query.getSignScheme().trim());
			wrapper.eq(StringUtils.hasText(query.getSecretKey()),
					PlatformChannelConfigDO::getSecretKey, query.getSecretKey().trim());
			wrapper.eq(StringUtils.hasText(query.getPrivateKeyEnc()),
					PlatformChannelConfigDO::getPrivateKeyEnc, query.getPrivateKeyEnc().trim());
			wrapper.eq(StringUtils.hasText(query.getPublicKey()),
					PlatformChannelConfigDO::getPublicKey, query.getPublicKey().trim());
			wrapper.eq(StringUtils.hasText(query.getMd5SecretEnc()),
					PlatformChannelConfigDO::getMd5SecretEnc, query.getMd5SecretEnc().trim());
			wrapper.eq(StringUtils.hasText(query.getCertPrivatePath()),
					PlatformChannelConfigDO::getCertPrivatePath, query.getCertPrivatePath().trim());
			wrapper.eq(StringUtils.hasText(query.getCertPublicPath()),
					PlatformChannelConfigDO::getCertPublicPath, query.getCertPublicPath().trim());
			wrapper.eq(StringUtils.hasText(query.getCertPassword()),
					PlatformChannelConfigDO::getCertPassword, query.getCertPassword().trim());
			wrapper.eq(StringUtils.hasText(query.getBindCallbackUrl()),
					PlatformChannelConfigDO::getBindCallbackUrl, query.getBindCallbackUrl().trim());
			wrapper.eq(StringUtils.hasText(query.getPayCallbackUrl()),
					PlatformChannelConfigDO::getPayCallbackUrl, query.getPayCallbackUrl().trim());
			wrapper.eq(StringUtils.hasText(query.getPayoutCallbackUrl()),
					PlatformChannelConfigDO::getPayoutCallbackUrl, query.getPayoutCallbackUrl().trim());
			wrapper.eq(StringUtils.hasText(query.getRefundCallbackUrl()),
					PlatformChannelConfigDO::getRefundCallbackUrl, query.getRefundCallbackUrl().trim());
			wrapper.eq(StringUtils.hasText(query.getBindModes()),
					PlatformChannelConfigDO::getBindModes, query.getBindModes().trim());
			wrapper.eq(StringUtils.hasText(query.getPayModes()),
					PlatformChannelConfigDO::getPayModes, query.getPayModes().trim());
			wrapper.eq(StringUtils.hasText(query.getPayoutModes()),
					PlatformChannelConfigDO::getPayoutModes, query.getPayoutModes().trim());
			wrapper.eq(StringUtils.hasText(query.getRefundModes()),
					PlatformChannelConfigDO::getRefundModes, query.getRefundModes().trim());
			wrapper.eq(StringUtils.hasText(query.getResultModes()),
					PlatformChannelConfigDO::getResultModes, query.getResultModes().trim());
			wrapper.eq(StringUtils.hasText(query.getExtraConfig()),
					PlatformChannelConfigDO::getExtraConfig, query.getExtraConfig().trim());
			wrapper.eq(query.getStatus() != null, PlatformChannelConfigDO::getStatus, query.getStatus());
			wrapper.eq(query.getSupportBind() != null, PlatformChannelConfigDO::isSupportBind, query.getSupportBind());
			wrapper.eq(query.getSupportPay() != null, PlatformChannelConfigDO::isSupportPay, query.getSupportPay());
			wrapper.eq(query.getSupportPayout() != null, PlatformChannelConfigDO::isSupportPayout, query.getSupportPayout());
			wrapper.eq(query.getSupportRefund() != null, PlatformChannelConfigDO::isSupportRefund, query.getSupportRefund());
			wrapper.eq(query.getSupportUnbind() != null, PlatformChannelConfigDO::isSupportUnbind, query.getSupportUnbind());
			wrapper.eq(query.getSupportCancel() != null, PlatformChannelConfigDO::isSupportCancel, query.getSupportCancel());
			wrapper.eq(query.getCallbackTimeoutSec() != null,
					PlatformChannelConfigDO::getCallbackTimeoutSec, query.getCallbackTimeoutSec());
			wrapper.eq(query.getUpdatedAt() != null, PlatformChannelConfigDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC");
		return pChannelConfigApiMapper.toPChannelConfigApiResponseList(platformChannelConfigService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
