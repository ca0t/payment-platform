package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.enums.status.CompensationTaskStatus;
import com.pay.domain.enums.type.OpType;
import com.pay.query.request.CompensationQueryCondition;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PlatformCompensationTaskService extends IService<PlatformCompensationTaskDO> {
	default Optional<PlatformCompensationTaskDO> selectByTaskId(String taskId) {
		return Optional.ofNullable(getById(taskId));
	}

	List<PlatformCompensationTaskDO> selectDueTasks(@Param("now") LocalDateTime now);

	boolean existsByBizNoAndStatus(@Param("bizNo") String bizNo, @Param("status") CompensationTaskStatus status);

	int markDone(@Param("taskId") String taskId);

	int markDoneByBizNoAndOpType(@Param("bizNo") String bizNo,
	                             @Param("opType") OpType opType,
	                             @Param("status") CompensationTaskStatus status);

	int incrementRetry(@Param("taskId") String taskId,
	                   @Param("nextQueryTime") LocalDateTime nextQueryTime);

	int claimForQuery(@Param("taskId") String taskId,
	                  @Param("now") LocalDateTime now,
	                  @Param("claimUntil") LocalDateTime claimUntil);

	int markExhausted(@Param("taskId") String taskId);

	List<PlatformCompensationTaskDO> selectByQuery(@Param("q") CompensationQueryCondition query);

	int resetExhaustedToPending();
}
