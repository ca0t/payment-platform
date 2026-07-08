package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformBindCardDO;
import com.pay.mapper.PlatformBindCardMapper;
import com.pay.service.PlatformBindCardService;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlatformBindCardServiceImpl
		extends ServiceImpl<PlatformBindCardMapper, PlatformBindCardDO>
		implements PlatformBindCardService {

	@Override
	public PlatformBindCardDO selectByIdAndUserIdNullable(@Param("id") Long id, @Param("userId") Long userId) {
		return baseMapper.selectByIdAndUserIdNullable(id, userId);
	}

	@Override
	public List<PlatformBindCardDO> selectByUserIdAndStatus(@Param("userId") Long userId,
	                                                        @Param("status") String status) {
		return baseMapper.selectByUserIdAndStatus(userId, status);
	}

	@Override
	public PlatformBindCardDO selectLatestByUserIdChannelCodeAndStatusNullable(@Param("userId") Long userId,
	                                                                            @Param("status") String status) {
		return baseMapper.selectLatestByUserIdChannelCodeAndStatusNullable(userId, status);
	}

	@Override
	public PlatformBindCardDO selectLatestByBindGroupNoAndStatusNullable(@Param("bindGroupNo") String bindGroupNo,
	                                                                     @Param("status") String status) {
		return baseMapper.selectLatestByBindGroupNoAndStatusNullable(bindGroupNo, status);
	}

	@Override
	public List<PlatformBindCardDO> selectByBindGroupNo(@Param("bindGroupNo") String bindGroupNo) {
		return baseMapper.selectByBindGroupNo(bindGroupNo);
	}

	@Override
	public List<PlatformBindCardDO> selectByBindGroupNosAndStatus(@Param("bindGroupNos") List<String> bindGroupNos,
	                                                              @Param("status") String status) {
		return baseMapper.selectByBindGroupNosAndStatus(bindGroupNos, status);
	}

	@Override
	public boolean existsByUserIdAndChannelCodeAndMask(@Param("userId") Long userId,
	                                                   @Param("channelCode") String channelCode,
	                                                   @Param("bankCardNoMask") String bankCardNoMask) {
		return baseMapper.existsByUserIdAndChannelCodeAndMask(userId, channelCode, bankCardNoMask);
	}

	@Override
	public int insertIgnore(PlatformBindCardDO card) {
		return baseMapper.insertIgnore(card);
	}

	@Override
	public int disableActiveByBindGroupNos(@Param("bindGroupNo") String bindGroupNos) {
		return baseMapper.disableActiveByBindGroupNos(bindGroupNos);
	}

	@Override
	public int updateGroupByBindGroupNo(@Param("bindGroupNo") String bindGroupNo) {
		return baseMapper.updateGroupByBindGroupNo(bindGroupNo);
	}

	@Override
	public int updateStatusByIdAndUserId(@Param("id") Long id,
	                                     @Param("userId") Long userId,
	                                     @Param("status") String status) {
		return baseMapper.updateStatusByIdAndUserId(id, userId, status);
	}
}
