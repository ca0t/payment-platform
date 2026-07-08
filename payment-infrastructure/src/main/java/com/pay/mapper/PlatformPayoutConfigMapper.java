package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformPayoutConfigDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

@Mapper
public interface PlatformPayoutConfigMapper extends BaseMapper<PlatformPayoutConfigDO> {
	default Optional<PlatformPayoutConfigDO> selectByKey(String configKey) {
		return Optional.ofNullable(selectById(configKey));
	}

	void upsert(PlatformPayoutConfigDO entity);
}
