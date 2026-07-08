package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformPayoutOrderDO;
import com.pay.query.request.PayoutOrderQueryCondition;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

public interface PlatformPayoutOrderService extends IService<PlatformPayoutOrderDO> {
	default Optional<PlatformPayoutOrderDO> selectByPayoutNo(String payoutNo) {
		return Optional.ofNullable(getById(payoutNo));
	}

	default Optional<PlatformPayoutOrderDO> selectByBizOrderNo(String bizOrderNo) {
		return Optional.ofNullable(selectByBizOrderNoNullable(bizOrderNo));
	}

	PlatformPayoutOrderDO selectByBizOrderNoNullable(@Param("bizOrderNo") String bizOrderNo);

	default Optional<PlatformPayoutOrderDO> selectByChannelTraceNo(String channelTraceNo) {
		return Optional.ofNullable(selectByChannelTraceNoNullable(channelTraceNo));
	}

	PlatformPayoutOrderDO selectByChannelTraceNoNullable(@Param("channelTraceNo") String channelTraceNo);

	int updateStatus(@Param("payoutNo") String payoutNo,
	                 @Param("status") String status,
	                 @Param("channelTraceNo") String channelTraceNo,
	                 @Param("failCode") String failCode,
	                 @Param("failMsg") String failMsg);

	List<PlatformPayoutOrderDO> selectByQuery(@Param("q") PayoutOrderQueryCondition query);
}
