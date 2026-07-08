package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformBindRouteConfigDO;
import com.pay.mapper.PlatformBindRouteConfigMapper;
import com.pay.service.PlatformBindRouteConfigService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlatformBindRouteConfigServiceImpl
		extends ServiceImpl<PlatformBindRouteConfigMapper, PlatformBindRouteConfigDO>
		implements PlatformBindRouteConfigService {

	@Override
	public List<PlatformBindRouteConfigDO> selectAllOrderBySort() {
		return baseMapper.selectAllOrderBySort();
	}

	@Override
	public Integer selectMaxSort() {
		return baseMapper.selectMaxSort();
	}

	@Override
	public void updateByChannelCode(PlatformBindRouteConfigDO entity) {
		baseMapper.updateByChannelCode(entity);
	}
}
