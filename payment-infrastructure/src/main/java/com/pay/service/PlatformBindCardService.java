package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformBindCardDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

public interface PlatformBindCardService extends IService<PlatformBindCardDO> {
	default Optional<PlatformBindCardDO> selectByIdAndUserId(Long id, Long userId) {
		return Optional.ofNullable(selectByIdAndUserIdNullable(id, userId));
	}

	PlatformBindCardDO selectByIdAndUserIdNullable(@Param("id") Long id, @Param("userId") Long userId);

	List<PlatformBindCardDO> selectByUserIdAndStatus(@Param("userId") Long userId, @Param("status") String status);

	default Optional<PlatformBindCardDO> selectLatestByUserIdChannelCodeAndStatus(Long userId, String status) {
		return Optional.ofNullable(selectLatestByUserIdChannelCodeAndStatusNullable(userId, status));
	}

	PlatformBindCardDO selectLatestByUserIdChannelCodeAndStatusNullable(@Param("userId") Long userId,
	                                                                    @Param("status") String status);

	default Optional<PlatformBindCardDO> selectLatestByBindGroupNoAndStatus(String bindGroupNo, String status) {
		return Optional.ofNullable(selectLatestByBindGroupNoAndStatusNullable(bindGroupNo, status));
	}

	PlatformBindCardDO selectLatestByBindGroupNoAndStatusNullable(@Param("bindGroupNo") String bindGroupNo,
	                                                              @Param("status") String status);

	List<PlatformBindCardDO> selectByBindGroupNo(@Param("bindGroupNo") String bindGroupNo);

	List<PlatformBindCardDO> selectByBindGroupNosAndStatus(@Param("bindGroupNos") List<String> bindGroupNos,
	                                                       @Param("status") String status);

	boolean existsByUserIdAndChannelCodeAndMask(@Param("userId") Long userId,
	                                            @Param("channelCode") String channelCode,
	                                            @Param("bankCardNoMask") String bankCardNoMask);

	int insertIgnore(PlatformBindCardDO card);

	int disableActiveByBindGroupNos(@Param("bindGroupNo") String bindGroupNos);

	int updateGroupByBindGroupNo(@Param("bindGroupNo") String bindGroupNo);

	int updateStatusByIdAndUserId(@Param("id") Long id,
	                              @Param("userId") Long userId,
	                              @Param("status") String status);
}
