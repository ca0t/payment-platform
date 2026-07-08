package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformBindRouteConfigDO;

import java.util.List;
import java.util.Optional;

public interface PlatformBindRouteConfigService extends IService<PlatformBindRouteConfigDO> {
	default Optional<PlatformBindRouteConfigDO> selectByChannelCode(String channelCode) {
		return Optional.ofNullable(getById(channelCode));
	}

	List<PlatformBindRouteConfigDO> selectAllOrderBySort();

	Integer selectMaxSort();

	void updateByChannelCode(PlatformBindRouteConfigDO entity);
}
