package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.query.request.RefundOrderQueryCondition;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

public interface PlatformRefundOrderService extends IService<PlatformRefundOrderDO> {
	default Optional<PlatformRefundOrderDO> selectByRefundNo(String refundNo) {
		return Optional.ofNullable(getById(refundNo));
	}

	default Optional<PlatformRefundOrderDO> selectByChannelTraceNo(String channelTraceNo) {
		return Optional.ofNullable(selectByChannelTraceNoNullable(channelTraceNo));
	}

	PlatformRefundOrderDO selectByChannelTraceNoNullable(@Param("channelTraceNo") String channelTraceNo);

	List<PlatformRefundOrderDO> selectByPayNo(@Param("payNo") String payNo);

	long sumRefundedAmount(@Param("payNo") String payNo);

	boolean existsActiveByPayNo(@Param("payNo") String payNo);

	int updateStatus(@Param("refundNo") String refundNo,
	                 @Param("status") String status,
	                 @Param("nextAction") String nextAction,
	                 @Param("channelTraceNo") String channelTraceNo);

	List<PlatformRefundOrderDO> selectByQuery(@Param("q") RefundOrderQueryCondition query);
}
