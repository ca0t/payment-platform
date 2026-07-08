package com.pay.open.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.open.api.convert.PPayOrderApiMapper;
import com.pay.open.api.dto.request.PPayOrderApiQueryCondition;
import com.pay.open.api.dto.response.PPayOrderApiResponse;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.service.PlatformPayOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PPayOrderApi {
	private final PlatformPayOrderService platformPayOrderService;
	private final PPayOrderApiMapper pPayOrderApiMapper;

	public PPayOrderApiResponse getByPayNo(String payNo) {
		return platformPayOrderService.selectByPayNo(normalize(payNo))
				.map(pPayOrderApiMapper::toPPayOrderApiResponse)
				.orElse(null);
	}

	public PPayOrderApiResponse getByChannelTraceNo(String channelTraceNo) {
		return platformPayOrderService.selectByChannelTraceNo(normalize(channelTraceNo))
				.map(pPayOrderApiMapper::toPPayOrderApiResponse)
				.orElse(null);
	}

	public List<PPayOrderApiResponse> getByBizBillNo(String bizBillNo) {
		if (!StringUtils.hasText(bizBillNo)) {
			return java.util.Collections.emptyList();
		}
		return pPayOrderApiMapper.toPPayOrderApiResponseList(
				platformPayOrderService.selectByBizBillNo(bizBillNo.trim()));
	}

	public List<PPayOrderApiResponse> condition(PPayOrderApiQueryCondition query) {
		LambdaQueryWrapper<PlatformPayOrderDO> wrapper = new LambdaQueryWrapper<>();
		if (query != null) {
			wrapper.eq(query.getId() != null, PlatformPayOrderDO::getId, query.getId());
			wrapper.eq(StringUtils.hasText(query.getPayNo()), PlatformPayOrderDO::getPayNo, query.getPayNo().trim());
			wrapper.eq(StringUtils.hasText(query.getBizPayNo()),
					PlatformPayOrderDO::getBizPayNo, query.getBizPayNo().trim());
			wrapper.eq(StringUtils.hasText(query.getBizBillNo()),
					PlatformPayOrderDO::getBizBillNo, query.getBizBillNo().trim());
			wrapper.eq(StringUtils.hasText(query.getBizOrderNo()),
					PlatformPayOrderDO::getBizOrderNo, query.getBizOrderNo().trim());
			wrapper.eq(query.getThisAmount() != null, PlatformPayOrderDO::getThisAmount, query.getThisAmount());
			wrapper.eq(StringUtils.hasText(query.getChannelCode()),
					PlatformPayOrderDO::getChannelCode, query.getChannelCode().trim());
			wrapper.eq(query.getPayMode() != null, PlatformPayOrderDO::getPayMode, query.getPayMode());
			wrapper.eq(query.getPaySource() != null, PlatformPayOrderDO::getPaySource, query.getPaySource());
			wrapper.eq(query.getUserCardId() != null, PlatformPayOrderDO::getUserCardId, query.getUserCardId());
			wrapper.eq(query.getUserId() != null, PlatformPayOrderDO::getUserId, query.getUserId());
			wrapper.eq(StringUtils.hasText(query.getOperatorUserId()),
					PlatformPayOrderDO::getOperatorUserId, query.getOperatorUserId().trim());
			wrapper.eq(StringUtils.hasText(query.getRemark()), PlatformPayOrderDO::getRemark, query.getRemark().trim());
			wrapper.eq(query.getStatus() != null, PlatformPayOrderDO::getStatus, query.getStatus());
			wrapper.eq(query.getHasRefund() != null, PlatformPayOrderDO::getHasRefund, query.getHasRefund());
			wrapper.eq(query.getAction() != null, PlatformPayOrderDO::getAction, query.getAction());
			wrapper.eq(query.getForceDeduct() != null, PlatformPayOrderDO::getForceDeduct, query.getForceDeduct());
			wrapper.eq(StringUtils.hasText(query.getChannelTraceNo()),
					PlatformPayOrderDO::getChannelTraceNo, query.getChannelTraceNo().trim());
			wrapper.eq(StringUtils.hasText(query.getRedirectUrl()),
					PlatformPayOrderDO::getRedirectUrl, query.getRedirectUrl().trim());
			wrapper.eq(StringUtils.hasText(query.getSceneParams()),
					PlatformPayOrderDO::getSceneParams, query.getSceneParams().trim());
			wrapper.eq(StringUtils.hasText(query.getNotifyUrl()),
					PlatformPayOrderDO::getNotifyUrl, query.getNotifyUrl().trim());
			wrapper.eq(query.getExpiredAt() != null, PlatformPayOrderDO::getExpiredAt, query.getExpiredAt());
			wrapper.eq(query.getPaidAt() != null, PlatformPayOrderDO::getPaidAt, query.getPaidAt());
			wrapper.eq(StringUtils.hasText(query.getFailCode()),
					PlatformPayOrderDO::getFailCode, query.getFailCode().trim());
			wrapper.eq(StringUtils.hasText(query.getFailMsg()),
					PlatformPayOrderDO::getFailMsg, query.getFailMsg().trim());
			wrapper.eq(query.getCreatedAt() != null, PlatformPayOrderDO::getCreatedAt, query.getCreatedAt());
			wrapper.eq(query.getUpdatedAt() != null, PlatformPayOrderDO::getUpdatedAt, query.getUpdatedAt());
		}
		wrapper.last("ORDER BY updated_at DESC, created_at DESC, id DESC");
		return pPayOrderApiMapper.toPPayOrderApiResponseList(platformPayOrderService.list(wrapper));
	}

	private String normalize(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
