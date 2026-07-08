package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformOpLogDO;
import com.pay.mapper.PlatformOpLogMapper;
import com.pay.service.PlatformOpLogService;
import com.pay.query.request.OpLogQueryCondition;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PlatformOpLogServiceImpl
		extends ServiceImpl<PlatformOpLogMapper, PlatformOpLogDO>
		implements PlatformOpLogService {

	@Override
	public int updateChannelRequest(@Param("id") long id,
	                                @Param("channelRequest") String channelRequest) {
		return baseMapper.updateChannelRequest(id, channelRequest);
	}

	@Override
	public int updateChannelResponse(@Param("id") long id,
	                                 @Param("channelResponse") String channelResponse,
	                                 @Param("resultStatus") String resultStatus,
	                                 @Param("failCode") String failCode,
	                                 @Param("failMsg") String failMsg,
	                                 @Param("durationMs") int durationMs) {
		return baseMapper.updateChannelResponse(id, channelResponse, resultStatus, failCode, failMsg, durationMs);
	}

	@Override
	public int updateBizResult(@Param("id") long id,
	                           @Param("channelResponse") String channelResponse,
	                           @Param("resultStatus") String resultStatus,
	                           @Param("failCode") String failCode,
	                           @Param("failMsg") String failMsg) {
		return baseMapper.updateBizResult(id, channelResponse, resultStatus, failCode, failMsg);
	}

	@Override
	public List<PlatformOpLogDO> selectByBizNo(@Param("bizNo") String bizNo) {
		return baseMapper.selectByBizNo(bizNo);
	}

	@Override
	public List<PlatformOpLogDO> selectByChannelAndTimeRange(@Param("channelCode") String channelCode,
	                                                         @Param("startTime") LocalDateTime startTime,
	                                                         @Param("endTime") LocalDateTime endTime) {
		return baseMapper.selectByChannelAndTimeRange(channelCode, startTime, endTime);
	}

	@Override
	public List<PlatformOpLogDO> selectByTraceId(@Param("traceId") String traceId) {
		return baseMapper.selectByTraceId(traceId);
	}

	@Override
	public List<PlatformOpLogDO> selectByQuery(@Param("q") OpLogQueryCondition query) {
		return baseMapper.selectByQuery(query);
	}
}
