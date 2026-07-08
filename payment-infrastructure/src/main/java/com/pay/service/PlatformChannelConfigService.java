package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformChannelConfigDO;

import java.util.Optional;

public interface PlatformChannelConfigService extends IService<PlatformChannelConfigDO> {
	default Optional<PlatformChannelConfigDO> selectByChannelCode(String channelCode) {
		return Optional.ofNullable(getById(channelCode));
	}

	void updateByChannelCode(PlatformChannelConfigDO entity);
}
