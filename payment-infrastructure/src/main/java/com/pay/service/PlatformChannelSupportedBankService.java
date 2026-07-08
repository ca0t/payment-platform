package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformChannelSupportedBankDO;
import com.pay.query.request.ChannelSupportBankQueryCondition;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

public interface PlatformChannelSupportedBankService extends IService<PlatformChannelSupportedBankDO> {
	List<PlatformChannelSupportedBankDO> selectByQuery(@Param("q") ChannelSupportBankQueryCondition query);

	List<PlatformChannelSupportedBankDO> selectByChannelCode(@Param("channelCode") String channelCode);

	default Optional<PlatformChannelSupportedBankDO> selectSupportedMatch(String channelCode,
	                                                                      String bankName,
	                                                                      String bankShortName) {
		return Optional.ofNullable(selectSupportedMatchNullable(channelCode, bankName, bankShortName));
	}

	PlatformChannelSupportedBankDO selectSupportedMatchNullable(@Param("channelCode") String channelCode,
	                                                            @Param("bankName") String bankName,
	                                                            @Param("bankShortName") String bankShortName);

	default Optional<PlatformChannelSupportedBankDO> selectUnsupportedMatch(String channelCode,
	                                                                        String bankName,
	                                                                        String bankShortName) {
		return Optional.ofNullable(selectUnsupportedMatchNullable(channelCode, bankName, bankShortName));
	}

	PlatformChannelSupportedBankDO selectUnsupportedMatchNullable(@Param("channelCode") String channelCode,
	                                                              @Param("bankName") String bankName,
	                                                              @Param("bankShortName") String bankShortName);

	default Optional<PlatformChannelSupportedBankDO> selectByChannelCodeAndBankCode(String channelCode,
	                                                                                 String bankCode) {
		return Optional.ofNullable(selectByChannelCodeAndBankCodeNullable(channelCode, bankCode));
	}

	PlatformChannelSupportedBankDO selectByChannelCodeAndBankCodeNullable(@Param("channelCode") String channelCode,
	                                                                      @Param("bankCode") String bankCode);

	void updateByIdSelective(PlatformChannelSupportedBankDO entity);
}
