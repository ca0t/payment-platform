package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformDeductRuleConfigDO;
import com.pay.mapper.PlatformDeductRuleConfigMapper;
import com.pay.service.PlatformDeductRuleConfigService;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlatformDeductRuleConfigServiceImpl
		extends ServiceImpl<PlatformDeductRuleConfigMapper, PlatformDeductRuleConfigDO>
		implements PlatformDeductRuleConfigService {

	@Override
	public List<PlatformDeductRuleConfigDO> selectAllOrderByChannelCode() {
		return baseMapper.selectAllOrderByChannelCode();
	}

	@Override
	public int deleteByChannelCode(@Param("channelCode") String channelCode) {
		return baseMapper.deleteByChannelCode(channelCode);
	}
}
