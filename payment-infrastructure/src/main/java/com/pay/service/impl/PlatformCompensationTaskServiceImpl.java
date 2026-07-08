package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.enums.status.CompensationTaskStatus;
import com.pay.domain.enums.type.OpType;
import com.pay.mapper.PlatformCompensationTaskMapper;
import com.pay.service.PlatformCompensationTaskService;
import com.pay.query.request.CompensationQueryCondition;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PlatformCompensationTaskServiceImpl
		extends ServiceImpl<PlatformCompensationTaskMapper, PlatformCompensationTaskDO>
		implements PlatformCompensationTaskService {

	@Override
	public List<PlatformCompensationTaskDO> selectDueTasks(@Param("now") LocalDateTime now) {
		return baseMapper.selectDueTasks(now);
	}

	@Override
	public boolean existsByBizNoAndStatus(@Param("bizNo") String bizNo,
	                                      @Param("status") CompensationTaskStatus status) {
		return baseMapper.existsByBizNoAndStatus(bizNo, status);
	}

	@Override
	public int markDone(@Param("taskId") String taskId) {
		return baseMapper.markDone(taskId);
	}

	@Override
	public int markDoneByBizNoAndOpType(@Param("bizNo") String bizNo,
	                                    @Param("opType") OpType opType,
	                                    @Param("status") CompensationTaskStatus status) {
		return baseMapper.markDoneByBizNoAndOpType(bizNo, opType, status);
	}

	@Override
	public int incrementRetry(@Param("taskId") String taskId,
	                          @Param("nextQueryTime") LocalDateTime nextQueryTime) {
		return baseMapper.incrementRetry(taskId, nextQueryTime);
	}

	@Override
	public int claimForQuery(@Param("taskId") String taskId,
	                         @Param("now") LocalDateTime now,
	                         @Param("claimUntil") LocalDateTime claimUntil) {
		return baseMapper.claimForQuery(taskId, now, claimUntil);
	}

	@Override
	public int markExhausted(@Param("taskId") String taskId) {
		return baseMapper.markExhausted(taskId);
	}

	@Override
	public List<PlatformCompensationTaskDO> selectByQuery(@Param("q") CompensationQueryCondition query) {
		return baseMapper.selectByQuery(query);
	}

	@Override
	public int resetExhaustedToPending() {
		return baseMapper.resetExhaustedToPending();
	}
}
