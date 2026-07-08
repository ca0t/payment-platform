package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PCompensationTaskApiMapper;
import com.pay.open.api.dto.request.PCompensationTaskApiQueryCondition;
import com.pay.open.api.dto.response.PCompensationTaskApiResponse;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.service.PlatformCompensationTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PCompensationTaskApi {
	private final PlatformCompensationTaskService platformCompensationTaskService;
	private final PCompensationTaskApiMapper pCompensationTaskApiMapper;

	public PCompensationTaskApiResponse getByTaskId(String taskId) {
		return platformCompensationTaskService.selectByTaskId(normalize(taskId))
				.map(pCompensationTaskApiMapper::toPCompensationTaskApiResponse)
				.orElse(null);
	}

	public List<PCompensationTaskApiResponse> getByBizNo(String bizNo) {
		LambdaQueryWrapper<PlatformCompensationTaskDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(StringUtils.hasText(bizNo), PlatformCompensationTaskDO::getBizNo, normalize(bizNo))
				.last("ORDER BY updated_at DESC, created_at DESC");
		return pCompensationTaskApiMapper.toPCompensationTaskApiResponseList(platformCompensationTaskService.list(wrapper));
	}

	public List<PCompensationTaskApiResponse> condition(PCompensationTaskApiQueryCondition query) {
		LambdaQueryWrapper<PlatformCompensationTaskDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getTaskId()),
					PlatformCompensationTaskDO::getTaskId, query.getTaskId().trim());
			wrapper.eq(StringUtils.hasText(query.getBizNo()),
					PlatformCompensationTaskDO::getBizNo, query.getBizNo().trim());
			wrapper.eq(query.getOpType() != null, PlatformCompensationTaskDO::getOpType, query.getOpType());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformCompensationTaskDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(StringUtils.hasText(query.getChannelTraceNo()),
					PlatformCompensationTaskDO::getChannelTraceNo, query.getChannelTraceNo().trim());
			wrapper.eq(query.getNextQueryTime() != null,
					PlatformCompensationTaskDO::getNextQueryTime, query.getNextQueryTime());
			wrapper.eq(query.getRetryCount() != null, PlatformCompensationTaskDO::getRetryCount, query.getRetryCount());
			wrapper.eq(query.getMaxRetry() != null, PlatformCompensationTaskDO::getMaxRetry, query.getMaxRetry());
			wrapper.eq(query.getStatus() != null, PlatformCompensationTaskDO::getStatus, query.getStatus());
			wrapper.eq(query.getCreatedAt() != null, PlatformCompensationTaskDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformCompensationTaskDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC");
		return pCompensationTaskApiMapper.toPCompensationTaskApiResponseList(
				platformCompensationTaskService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
