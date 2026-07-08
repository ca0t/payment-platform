package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PBillPaymentSessionApiMapper;
import com.pay.open.api.dto.request.PBillPaymentSessionApiQueryCondition;
import com.pay.open.api.dto.response.PBillPaymentSessionApiResponse;
import com.pay.domain.entity.PlatformBillPaymentSessionDO;
import com.pay.service.PlatformBillPaymentSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PBillPaymentSessionApi {
	private final PlatformBillPaymentSessionService platformBillPaymentSessionService;
	private final PBillPaymentSessionApiMapper pBillPaymentSessionApiMapper;

	public Optional<PBillPaymentSessionApiResponse> getByBizBillNo(String bizBillNo) {
		return platformBillPaymentSessionService
				.selectByBizBillNo(normalizeBizBillNo(bizBillNo))
				.map(pBillPaymentSessionApiMapper::toPBillPaymentSessionApiResponse);
	}

	public List<PBillPaymentSessionApiResponse> condition(PBillPaymentSessionApiQueryCondition query) {
		LambdaQueryWrapper<PlatformBillPaymentSessionDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(StringUtils.hasText(query.getBizBillNo()),
					PlatformBillPaymentSessionDO::getBizBillNo, query.getBizBillNo().trim());
			wrapper.eq(query.getUserId() != null, PlatformBillPaymentSessionDO::getUserId, query.getUserId());
			wrapper.eq(query.getTotalAmount() != null, PlatformBillPaymentSessionDO::getTotalAmount, query.getTotalAmount());
			wrapper.eq(query.getPaidAmount() != null, PlatformBillPaymentSessionDO::getPaidAmount, query.getPaidAmount());
			wrapper.eq(query.getStatus() != null, PlatformBillPaymentSessionDO::getStatus, query.getStatus());
			wrapper.eq(query.getVersion() > 0, PlatformBillPaymentSessionDO::getVersion, query.getVersion());
			wrapper.eq(query.getCreatedAt() != null, PlatformBillPaymentSessionDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformBillPaymentSessionDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC");
		return pBillPaymentSessionApiMapper.toPBillPaymentSessionApiResponseList(
				platformBillPaymentSessionService.list(wrapper));
	}

	private String normalizeBizBillNo(String bizBillNo) {
		return StringUtils.hasText(bizBillNo) ? bizBillNo.trim() : null;
	}
}
