package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformPayoutConfigDO;
import com.pay.mapper.PlatformPayoutConfigMapper;
import com.pay.service.PlatformPayoutConfigService;
import org.springframework.stereotype.Service;

@Service
public class PlatformPayoutConfigServiceImpl
		extends ServiceImpl<PlatformPayoutConfigMapper, PlatformPayoutConfigDO>
		implements PlatformPayoutConfigService {

	@Override
	public void upsert(PlatformPayoutConfigDO entity) {
		baseMapper.upsert(entity);
	}
}
