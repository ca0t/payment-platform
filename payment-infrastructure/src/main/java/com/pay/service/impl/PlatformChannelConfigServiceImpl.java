package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformChannelConfigDO;
import com.pay.mapper.PlatformChannelConfigMapper;
import com.pay.service.PlatformChannelConfigService;
import org.springframework.stereotype.Service;

@Service
public class PlatformChannelConfigServiceImpl
		extends ServiceImpl<PlatformChannelConfigMapper, PlatformChannelConfigDO>
		implements PlatformChannelConfigService {

	@Override
	public void updateByChannelCode(PlatformChannelConfigDO entity) {
		baseMapper.updateByChannelCode(entity);
	}
}
