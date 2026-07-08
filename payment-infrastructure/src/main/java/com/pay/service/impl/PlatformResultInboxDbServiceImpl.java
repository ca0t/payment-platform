package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformResultInboxDO;
import com.pay.mapper.PlatformResultInboxMapper;
import com.pay.service.PlatformResultInboxDbService;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PlatformResultInboxDbServiceImpl
		extends ServiceImpl<PlatformResultInboxMapper, PlatformResultInboxDO>
		implements PlatformResultInboxDbService {

	@Override
	public boolean existsByDedupeKey(@Param("dedupeKey") String dedupeKey) {
		return baseMapper.existsByDedupeKey(dedupeKey);
	}

	@Override
	public List<PlatformResultInboxDO> selectAvailable(@Param("now") LocalDateTime now,
	                                                   @Param("limit") int limit) {
		return baseMapper.selectAvailable(now, limit);
	}

	@Override
	public int claim(@Param("eventId") String eventId,
	                 @Param("claimedBy") String claimedBy,
	                 @Param("claimUntil") LocalDateTime claimUntil,
	                 @Param("now") LocalDateTime now) {
		return baseMapper.claim(eventId, claimedBy, claimUntil, now);
	}

	@Override
	public int claimImmediate(@Param("eventId") String eventId,
	                          @Param("claimedBy") String claimedBy,
	                          @Param("claimUntil") LocalDateTime claimUntil) {
		return baseMapper.claimImmediate(eventId, claimedBy, claimUntil);
	}

	@Override
	public int markDone(@Param("eventId") String eventId) {
		return baseMapper.markDone(eventId);
	}

	@Override
	public int markRetry(@Param("eventId") String eventId,
	                     @Param("availableAt") LocalDateTime availableAt,
	                     @Param("lastError") String lastError) {
		return baseMapper.markRetry(eventId, availableAt, lastError);
	}

	@Override
	public int markDead(@Param("eventId") String eventId,
	                    @Param("lastError") String lastError) {
		return baseMapper.markDead(eventId, lastError);
	}
}
