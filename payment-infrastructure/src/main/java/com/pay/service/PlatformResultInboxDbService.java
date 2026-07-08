package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformResultInboxDO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PlatformResultInboxDbService extends IService<PlatformResultInboxDO> {
	boolean existsByDedupeKey(@Param("dedupeKey") String dedupeKey);

	List<PlatformResultInboxDO> selectAvailable(@Param("now") LocalDateTime now,
	                                            @Param("limit") int limit);

	int claim(@Param("eventId") String eventId,
	          @Param("claimedBy") String claimedBy,
	          @Param("claimUntil") LocalDateTime claimUntil,
	          @Param("now") LocalDateTime now);

	int claimImmediate(@Param("eventId") String eventId,
	                   @Param("claimedBy") String claimedBy,
	                   @Param("claimUntil") LocalDateTime claimUntil);

	int markDone(@Param("eventId") String eventId);

	int markRetry(@Param("eventId") String eventId,
	              @Param("availableAt") LocalDateTime availableAt,
	              @Param("lastError") String lastError);

	int markDead(@Param("eventId") String eventId,
	             @Param("lastError") String lastError);
}
