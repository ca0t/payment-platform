package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PChannelAdapterApiMapper;
import com.pay.open.api.dto.request.PChannelAdapterApiQueryCondition;
import com.pay.open.api.dto.response.PChannelAdapterApiResponse;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import com.pay.domain.enums.type.ChannelAdapterSourceType;
import com.pay.service.PlatformChannelAdapterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PChannelAdapterApi {
	private final PlatformChannelAdapterService platformChannelAdapterService;
	private final PChannelAdapterApiMapper pChannelAdapterApiMapper;

	public List<PChannelAdapterApiResponse> all() {
		LambdaQueryWrapper<PlatformChannelAdapterDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.last("ORDER BY updated_at DESC, created_at DESC");
		return pChannelAdapterApiMapper.toPChannelAdapterApiResponseList(platformChannelAdapterService.list(wrapper));
	}

	public PChannelAdapterApiResponse getByAdapterType(String adapterType) {
		return platformChannelAdapterService.selectByAdapterType(normalize(adapterType))
				.map(pChannelAdapterApiMapper::toPChannelAdapterApiResponse)
				.orElse(null);
	}

	public List<PChannelAdapterApiResponse> getBySourceType(ChannelAdapterSourceType sourceType) {
		if (sourceType == null) {
			return java.util.Collections.emptyList();
		}
		return pChannelAdapterApiMapper.toPChannelAdapterApiResponseList(
				platformChannelAdapterService.selectBySourceType(sourceType));
	}

	public List<PChannelAdapterApiResponse> condition(PChannelAdapterApiQueryCondition query) {
		LambdaQueryWrapper<PlatformChannelAdapterDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getAdapterType()),
					PlatformChannelAdapterDO::getAdapterType, query.getAdapterType().trim());
			wrapper.eq(StringUtils.hasText(query.getAdapterName()),
					PlatformChannelAdapterDO::getAdapterName, query.getAdapterName().trim());
			wrapper.eq(query.getSourceType() != null, PlatformChannelAdapterDO::getSourceType, query.getSourceType());
			wrapper.eq(StringUtils.hasText(query.getAdapterClassName()),
					PlatformChannelAdapterDO::getAdapterClassName, query.getAdapterClassName().trim());
			wrapper.eq(StringUtils.hasText(query.getJarFileName()),
					PlatformChannelAdapterDO::getJarFileName, query.getJarFileName().trim());
			wrapper.eq(StringUtils.hasText(query.getJarFilePath()),
					PlatformChannelAdapterDO::getJarFilePath, query.getJarFilePath().trim());
			wrapper.eq(StringUtils.hasText(query.getPluginVersion()),
					PlatformChannelAdapterDO::getPluginVersion, query.getPluginVersion().trim());
			wrapper.eq(StringUtils.hasText(query.getJarFingerprint()),
					PlatformChannelAdapterDO::getJarFingerprint, query.getJarFingerprint().trim());
			wrapper.eq(query.getStatus() != null, PlatformChannelAdapterDO::getStatus, query.getStatus());
			wrapper.eq(query.getLastScanAt() != null, PlatformChannelAdapterDO::getLastScanAt, query.getLastScanAt());
			wrapper.eq(query.getLoadedAt() != null, PlatformChannelAdapterDO::getLoadedAt, query.getLoadedAt());
			wrapper.eq(StringUtils.hasText(query.getLastErrorMessage()),
					PlatformChannelAdapterDO::getLastErrorMessage, query.getLastErrorMessage().trim());
			wrapper.eq(query.getCreatedAt() != null, PlatformChannelAdapterDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformChannelAdapterDO::getUpdatedAt, query.getUpdatedAt());
			wrapper.eq(query.getRegistered() != null, PlatformChannelAdapterDO::isRegistered, query.getRegistered());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC");
		return pChannelAdapterApiMapper.toPChannelAdapterApiResponseList(platformChannelAdapterService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
