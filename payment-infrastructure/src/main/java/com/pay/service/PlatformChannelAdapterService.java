package com.pay.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import com.pay.domain.enums.type.ChannelAdapterSourceType;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public interface PlatformChannelAdapterService extends IService<PlatformChannelAdapterDO> {
	default Optional<PlatformChannelAdapterDO> selectByAdapterType(String adapterType) {
		return Optional.ofNullable(getById(adapterType));
	}

	default List<PlatformChannelAdapterDO> selectBySourceType(ChannelAdapterSourceType sourceType) {
		return list(new LambdaQueryWrapper<PlatformChannelAdapterDO>()
				.eq(PlatformChannelAdapterDO::getSourceType, sourceType));
	}

	default List<PlatformChannelAdapterDO> selectByAdapterTypes(Collection<String> adapterTypes) {
		if (adapterTypes == null || adapterTypes.isEmpty()) {
			return Collections.emptyList();
		}
		return list(new LambdaQueryWrapper<PlatformChannelAdapterDO>()
				.in(PlatformChannelAdapterDO::getAdapterType, adapterTypes));
	}
}
