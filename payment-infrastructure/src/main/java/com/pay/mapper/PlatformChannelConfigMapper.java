package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformChannelConfigDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

// BaseMapper 已提供: insert / selectById / updateById / selectList 等通用方法
@Mapper
public interface PlatformChannelConfigMapper extends BaseMapper<PlatformChannelConfigDO> {
	// selectById(channelCode) 已由 BaseMapper 提供
	// 保留别名方法供业务层调用习惯
	default Optional<PlatformChannelConfigDO> selectByChannelCode(String channelCode) {
		return Optional.ofNullable(selectById(channelCode));
	}

	void updateByChannelCode(PlatformChannelConfigDO entity);
}
