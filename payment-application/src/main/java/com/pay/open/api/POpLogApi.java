package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.POpLogApiMapper;
import com.pay.open.api.dto.request.POpLogApiQueryCondition;
import com.pay.open.api.dto.response.POpLogApiResponse;
import com.pay.domain.entity.PlatformOpLogDO;
import com.pay.service.PlatformOpLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class POpLogApi {
	private final PlatformOpLogService platformOpLogService;
	private final POpLogApiMapper pOpLogApiMapper;

	public POpLogApiResponse getById(Long id) {
		PlatformOpLogDO opLog = id == null ? null : platformOpLogService.getById(id);
		return opLog == null ? null : pOpLogApiMapper.toPOpLogApiResponse(opLog);
	}

	public List<POpLogApiResponse> getByBizNo(String bizNo) {
		if (!StringUtils.hasText(bizNo)) {
			return java.util.Collections.emptyList();
		}
		return pOpLogApiMapper.toPOpLogApiResponseList(platformOpLogService.selectByBizNo(bizNo.trim()));
	}

	public List<POpLogApiResponse> getByTraceId(String traceId) {
		if (!StringUtils.hasText(traceId)) {
			return java.util.Collections.emptyList();
		}
		return pOpLogApiMapper.toPOpLogApiResponseList(platformOpLogService.selectByTraceId(traceId.trim()));
	}

	public List<POpLogApiResponse> condition(POpLogApiQueryCondition query) {
		LambdaQueryWrapper<PlatformOpLogDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(query.getId() != null, PlatformOpLogDO::getId, query.getId());
			wrapper.eq(StringUtils.hasText(query.getBizNo()), PlatformOpLogDO::getBizNo, query.getBizNo().trim());
			wrapper.eq(query.getOpType() != null, PlatformOpLogDO::getOpType, query.getOpType());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformOpLogDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(query.getReqSource() != null, PlatformOpLogDO::getReqSource, query.getReqSource());
			wrapper.eq(StringUtils.hasText(query.getBizRequest()),
					PlatformOpLogDO::getBizRequest, query.getBizRequest().trim());
			wrapper.eq(StringUtils.hasText(query.getChannelRequest()),
					PlatformOpLogDO::getChannelRequest, query.getChannelRequest().trim());
			wrapper.eq(StringUtils.hasText(query.getChannelResponse()),
					PlatformOpLogDO::getChannelResponse, query.getChannelResponse().trim());
			wrapper.eq(query.getResultStatus() != null, PlatformOpLogDO::getResultStatus, query.getResultStatus());
			wrapper.eq(StringUtils.hasText(query.getFailCode()), PlatformOpLogDO::getFailCode, query.getFailCode().trim());
			wrapper.eq(StringUtils.hasText(query.getFailMsg()), PlatformOpLogDO::getFailMsg, query.getFailMsg().trim());
			wrapper.eq(query.getDurationMs() != null, PlatformOpLogDO::getDurationMs, query.getDurationMs());
			wrapper.eq(StringUtils.hasText(query.getTraceId()), PlatformOpLogDO::getTraceId, query.getTraceId().trim());
			wrapper.eq(StringUtils.hasText(query.getOperator()), PlatformOpLogDO::getOperator, query.getOperator().trim());
			wrapper.eq(StringUtils.hasText(query.getServerIp()), PlatformOpLogDO::getServerIp, query.getServerIp().trim());
			wrapper.eq(query.getCreatedAt() != null, PlatformOpLogDO::getCreatedAt, query.getCreatedAt());
		}
		wrapper.last("ORDER BY created_at DESC, id DESC");
		return pOpLogApiMapper.toPOpLogApiResponseList(platformOpLogService.list(wrapper));
	}
}
