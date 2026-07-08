package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformBillRouteConfigDO;
import com.pay.mapper.PlatformBillRouteConfigMapper;
import com.pay.service.PlatformBillRouteConfigService;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlatformBillRouteConfigServiceImpl
		extends ServiceImpl<PlatformBillRouteConfigMapper, PlatformBillRouteConfigDO>
		implements PlatformBillRouteConfigService {

	@Override
	public List<PlatformBillRouteConfigDO> selectAllOrderByBillType() {
		return baseMapper.selectAllOrderByBillType();
	}

	@Override
	public List<PlatformBillRouteConfigDO> selectByBillType(@Param("billType") String billType) {
		return baseMapper.selectByBillType(billType);
	}

	@Override
	public PlatformBillRouteConfigDO selectByBillTypeAndChannelCode(@Param("billType") String billType,
	                                                                @Param("channelCode") String channelCode) {
		return baseMapper.selectByBillTypeAndChannelCode(billType, channelCode);
	}

	@Override
	public void deleteByBillType(@Param("billType") String billType) {
		baseMapper.deleteByBillType(billType);
	}
}
