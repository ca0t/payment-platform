package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.enums.status.CompensationTaskStatus;
import com.pay.domain.enums.type.OpType;
import com.pay.query.request.CompensationQueryCondition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Mapper
public interface PlatformCompensationTaskMapper extends BaseMapper<PlatformCompensationTaskDO> {
	default Optional<PlatformCompensationTaskDO> selectByTaskId(String taskId) {
		return Optional.ofNullable(selectById(taskId));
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

	/** 将所有 EXHAUSTED 任务重置为 PENDING，供管理后台批量重试 */
	int resetExhaustedToPending();
}
