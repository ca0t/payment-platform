package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformOpLogDO;
import com.pay.query.request.OpLogQueryCondition;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PlatformOpLogService extends IService<PlatformOpLogDO> {
	int updateChannelRequest(@Param("id") long id,
	                         @Param("channelRequest") String channelRequest);

	int updateChannelResponse(@Param("id") long id,
	                          @Param("channelResponse") String channelResponse,
	                          @Param("resultStatus") String resultStatus,
	                          @Param("failCode") String failCode,
	                          @Param("failMsg") String failMsg,
	                          @Param("durationMs") int durationMs);

	int updateBizResult(@Param("id") long id,
	                    @Param("channelResponse") String channelResponse,
	                    @Param("resultStatus") String resultStatus,
	                    @Param("failCode") String failCode,
	                    @Param("failMsg") String failMsg);

	List<PlatformOpLogDO> selectByBizNo(@Param("bizNo") String bizNo);

	List<PlatformOpLogDO> selectByChannelAndTimeRange(@Param("channelCode") String channelCode,
	                                                  @Param("startTime") LocalDateTime startTime,
	                                                  @Param("endTime") LocalDateTime endTime);

	List<PlatformOpLogDO> selectByTraceId(@Param("traceId") String traceId);

	List<PlatformOpLogDO> selectByQuery(@Param("q") OpLogQueryCondition query);
}
