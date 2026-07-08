package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PPluginScanHistoryApiMapper;
import com.pay.open.api.dto.request.PPluginScanHistoryApiQueryCondition;
import com.pay.open.api.dto.response.PPluginScanHistoryApiResponse;
import com.pay.domain.entity.PlatformPluginScanHistoryDO;
import com.pay.service.PlatformPluginScanHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PPluginScanHistoryApi {
	private final PlatformPluginScanHistoryService platformPluginScanHistoryService;
	private final PPluginScanHistoryApiMapper pPluginScanHistoryApiMapper;

	public PPluginScanHistoryApiResponse getById(Long id) {
		PlatformPluginScanHistoryDO scanHistory = id == null ? null : platformPluginScanHistoryService.getById(id);
		return scanHistory == null ? null : pPluginScanHistoryApiMapper.toPPluginScanHistoryApiResponse(scanHistory);
	}

	public List<PPluginScanHistoryApiResponse> condition(PPluginScanHistoryApiQueryCondition query) {
		LambdaQueryWrapper<PlatformPluginScanHistoryDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(query.getId() != null, PlatformPluginScanHistoryDO::getId, query.getId());
			wrapper.eq(StringUtils.hasText(query.getScanBatchNo()),
					PlatformPluginScanHistoryDO::getScanBatchNo, query.getScanBatchNo().trim());
			wrapper.eq(StringUtils.hasText(query.getPluginDir()),
					PlatformPluginScanHistoryDO::getPluginDir, query.getPluginDir().trim());
			wrapper.eq(query.getScannedJarCount() != null,
					PlatformPluginScanHistoryDO::getScannedJarCount, query.getScannedJarCount());
			wrapper.eq(query.getLoadedAdapterCount() != null,
					PlatformPluginScanHistoryDO::getLoadedAdapterCount, query.getLoadedAdapterCount());
			wrapper.eq(query.getSkippedJarCount() != null,
					PlatformPluginScanHistoryDO::getSkippedJarCount, query.getSkippedJarCount());
			wrapper.eq(query.getFailedJarCount() != null,
					PlatformPluginScanHistoryDO::getFailedJarCount, query.getFailedJarCount());
			wrapper.eq(query.getStatus() != null, PlatformPluginScanHistoryDO::getStatus, query.getStatus());
			wrapper.eq(StringUtils.hasText(query.getMessage()),
					PlatformPluginScanHistoryDO::getMessage, query.getMessage().trim());
			wrapper.eq(StringUtils.hasText(query.getDetailLog()),
					PlatformPluginScanHistoryDO::getDetailLog, query.getDetailLog().trim());
			wrapper.eq(query.getDurationMs() != null, PlatformPluginScanHistoryDO::getDurationMs, query.getDurationMs());
			wrapper.eq(query.getScannedAt() != null, PlatformPluginScanHistoryDO::getScannedAt, query.getScannedAt());
			wrapper.eq(query.getCreatedAt() != null, PlatformPluginScanHistoryDO::getCreatedAt, query.getCreatedAt());
		}
		wrapper.last("ORDER BY created_at DESC, id DESC");
		return pPluginScanHistoryApiMapper.toPPluginScanHistoryApiResponseList(
				platformPluginScanHistoryService.list(wrapper));
	}
}
