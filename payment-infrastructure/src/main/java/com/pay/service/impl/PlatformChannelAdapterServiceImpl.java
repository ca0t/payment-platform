package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import com.pay.domain.enums.status.ChannelAdapterStatus;
import com.pay.domain.enums.type.ChannelAdapterSourceType;
import com.pay.exception.PaymentException;
import com.pay.mapper.PlatformChannelAdapterMapper;
import com.pay.service.PlatformChannelAdapterService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class PlatformChannelAdapterServiceImpl
		extends ServiceImpl<PlatformChannelAdapterMapper, PlatformChannelAdapterDO>
		implements PlatformChannelAdapterService {

	@Transactional
	public void upsertPluginAdapters(List<PlatformChannelAdapterDO> adapters, LocalDateTime scanTime) {
		List<PlatformChannelAdapterDO> pluginRecords = adapters == null ? java.util.Collections.emptyList() : adapters;
		Map<String, PlatformChannelAdapterDO> existingMap = new HashMap<>();
		list().forEach(item -> existingMap.put(item.getAdapterType(), item));

		for (PlatformChannelAdapterDO adapter : pluginRecords) {
			if (org.apache.commons.lang3.StringUtils.isBlank(adapter.getAdapterType())) {
				continue;
			}
			PlatformChannelAdapterDO existing = existingMap.get(adapter.getAdapterType());
			if (existing == null) {
				adapter.setSourceType(ChannelAdapterSourceType.PLUGIN);
				adapter.setLastScanAt(scanTime);
				save(adapter);
				continue;
			}

			existing.setAdapterName(defaultIfBlank(adapter.getAdapterName(), existing.getAdapterName()));
			existing.setSourceType(ChannelAdapterSourceType.PLUGIN);
			existing.setAdapterClassName(adapter.getAdapterClassName());
			existing.setJarFileName(adapter.getJarFileName());
			existing.setJarFilePath(adapter.getJarFilePath());
			existing.setPluginVersion(adapter.getPluginVersion());
			existing.setJarFingerprint(adapter.getJarFingerprint());
			existing.setStatus(adapter.getStatus() == null ? ChannelAdapterStatus.LOADED : adapter.getStatus());
			existing.setLastScanAt(scanTime);
			existing.setLoadedAt(adapter.getLoadedAt());
			existing.setLastErrorMessage(adapter.getLastErrorMessage());
			updateById(existing);
		}
	}

	@Transactional
	public void markPluginUnloaded(String adapterType, LocalDateTime operateTime, String message) {
		PlatformChannelAdapterDO entity = selectByAdapterType(adapterType)
				.orElseThrow(() -> new PaymentException("NOT_FOUND", "插件适配器不存在: " + adapterType));
		entity.setStatus(ChannelAdapterStatus.UNLOADED);
		entity.setLastScanAt(operateTime);
		entity.setLastErrorMessage(message);
		updateById(entity);
	}

	@Transactional
	public void markPluginMissing(String adapterType, LocalDateTime operateTime, String message) {
		PlatformChannelAdapterDO entity = selectByAdapterType(adapterType)
				.orElseThrow(() -> new PaymentException("NOT_FOUND", "插件适配器不存在: " + adapterType));
		entity.setStatus(ChannelAdapterStatus.MISSING);
		entity.setLastScanAt(operateTime);
		entity.setLastErrorMessage(message);
		updateById(entity);
	}

	private String defaultIfBlank(String value, String fallback) {
		return org.apache.commons.lang3.StringUtils.isNotBlank(value) ? value : fallback;
	}
}
