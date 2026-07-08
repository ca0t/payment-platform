package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformIdempotentRecordDO;

public interface PlatformIdempotentRecordService extends IService<PlatformIdempotentRecordDO> {
	default boolean existsByIdempotentKey(String key) {
		return getById(key) != null;
	}

	int insertIgnore(PlatformIdempotentRecordDO record);
}
