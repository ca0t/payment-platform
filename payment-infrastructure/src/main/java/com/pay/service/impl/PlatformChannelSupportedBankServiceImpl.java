package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformChannelSupportedBankDO;
import com.pay.mapper.PlatformChannelSupportedBankMapper;
import com.pay.query.request.ChannelSupportBankQueryCondition;
import com.pay.service.PlatformChannelSupportedBankService;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlatformChannelSupportedBankServiceImpl
		extends ServiceImpl<PlatformChannelSupportedBankMapper, PlatformChannelSupportedBankDO>
		implements PlatformChannelSupportedBankService {

	@Override
	public List<PlatformChannelSupportedBankDO> selectByQuery(@Param("q") ChannelSupportBankQueryCondition query) {
		return baseMapper.selectByQuery(query);
	}

	@Override
	public List<PlatformChannelSupportedBankDO> selectByChannelCode(@Param("channelCode") String channelCode) {
		return baseMapper.selectByChannelCode(channelCode);
	}

	@Override
	public PlatformChannelSupportedBankDO selectSupportedMatchNullable(@Param("channelCode") String channelCode,
	                                                                   @Param("bankName") String bankName,
	                                                                   @Param("bankShortName") String bankShortName) {
		return baseMapper.selectSupportedMatchNullable(channelCode, bankName, bankShortName);
	}

	@Override
	public PlatformChannelSupportedBankDO selectUnsupportedMatchNullable(@Param("channelCode") String channelCode,
	                                                                     @Param("bankName") String bankName,
	                                                                     @Param("bankShortName") String bankShortName) {
		return baseMapper.selectUnsupportedMatchNullable(channelCode, bankName, bankShortName);
	}

	@Override
	public PlatformChannelSupportedBankDO selectByChannelCodeAndBankCodeNullable(@Param("channelCode") String channelCode,
	                                                                             @Param("bankCode") String bankCode) {
		return baseMapper.selectByChannelCodeAndBankCodeNullable(channelCode, bankCode);
	}

	@Override
	public void updateByIdSelective(PlatformChannelSupportedBankDO entity) {
		baseMapper.updateByIdSelective(entity);
	}
}
