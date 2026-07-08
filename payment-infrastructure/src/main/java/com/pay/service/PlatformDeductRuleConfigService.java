package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformDeductRuleConfigDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

public interface PlatformDeductRuleConfigService extends IService<PlatformDeductRuleConfigDO> {
	List<PlatformDeductRuleConfigDO> selectAllOrderByChannelCode();

	default Optional<PlatformDeductRuleConfigDO> selectByChannelCode(String channelCode) {
		return Optional.ofNullable(getById(channelCode));
	}

	int deleteByChannelCode(@Param("channelCode") String channelCode);
}
