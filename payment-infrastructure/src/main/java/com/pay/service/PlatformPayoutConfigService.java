package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformPayoutConfigDO;

import java.util.Optional;

public interface PlatformPayoutConfigService extends IService<PlatformPayoutConfigDO> {
	default Optional<PlatformPayoutConfigDO> selectByKey(String configKey) {
		return Optional.ofNullable(getById(configKey));
	}

	void upsert(PlatformPayoutConfigDO entity);
}
