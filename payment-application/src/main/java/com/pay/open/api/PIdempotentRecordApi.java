package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PIdempotentRecordApiMapper;
import com.pay.open.api.dto.request.PIdempotentRecordApiQueryCondition;
import com.pay.open.api.dto.response.PIdempotentRecordApiResponse;
import com.pay.domain.entity.PlatformIdempotentRecordDO;
import com.pay.service.PlatformIdempotentRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PIdempotentRecordApi {
	private final PlatformIdempotentRecordService platformIdempotentRecordService;
	private final PIdempotentRecordApiMapper pIdempotentRecordApiMapper;

	public PIdempotentRecordApiResponse getByIdempotentKey(String idempotentKey) {
		PlatformIdempotentRecordDO record = platformIdempotentRecordService.getById(normalize(idempotentKey));
		return record == null ? null : pIdempotentRecordApiMapper.toPIdempotentRecordApiResponse(record);
	}

	public List<PIdempotentRecordApiResponse> getByBizNo(String bizNo) {
		LambdaQueryWrapper<PlatformIdempotentRecordDO> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(StringUtils.hasText(bizNo), PlatformIdempotentRecordDO::getBizNo, normalize(bizNo))
				.last("ORDER BY created_at DESC");
		return pIdempotentRecordApiMapper.toPIdempotentRecordApiResponseList(
				platformIdempotentRecordService.list(wrapper));
	}

	public List<PIdempotentRecordApiResponse> condition(PIdempotentRecordApiQueryCondition query) {
		LambdaQueryWrapper<PlatformIdempotentRecordDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getIdempotentKey()),
					PlatformIdempotentRecordDO::getIdempotentKey, query.getIdempotentKey().trim());
			wrapper.eq(StringUtils.hasText(query.getBizNo()),
					PlatformIdempotentRecordDO::getBizNo, query.getBizNo().trim());
			wrapper.eq(query.getCreatedAt() != null, PlatformIdempotentRecordDO::getCreatedAt, query.getCreatedAt());
		}
		wrapper.last("ORDER BY created_at DESC");
		return pIdempotentRecordApiMapper.toPIdempotentRecordApiResponseList(
				platformIdempotentRecordService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
