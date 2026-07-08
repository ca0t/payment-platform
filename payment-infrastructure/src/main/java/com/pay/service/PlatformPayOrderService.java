package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.query.request.PayOrderQueryCondition;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PlatformPayOrderService extends IService<PlatformPayOrderDO> {
	default Optional<PlatformPayOrderDO> selectByPayNo(String payNo) {
		return Optional.ofNullable(selectByPayNoNullable(payNo));
	}

	PlatformPayOrderDO selectByPayNoNullable(@Param("payNo") String payNo);

	default Optional<PlatformPayOrderDO> selectByPayNoForUpdate(String payNo) {
		return Optional.ofNullable(selectByPayNoForUpdateNullable(payNo));
	}

	PlatformPayOrderDO selectByPayNoForUpdateNullable(@Param("payNo") String payNo);

	default Optional<PlatformPayOrderDO> selectByChannelTraceNo(String channelTraceNo) {
		return Optional.ofNullable(selectByChannelTraceNoNullable(channelTraceNo));
	}

	PlatformPayOrderDO selectByChannelTraceNoNullable(@Param("channelTraceNo") String channelTraceNo);

	List<PlatformPayOrderDO> selectByBizBillNo(@Param("bizBillNo") String bizBillNo);

	List<PlatformPayOrderDO> selectActiveByBizBillNo(@Param("bizBillNo") String bizBillNo);

	List<PlatformPayOrderDO> selectExpiredActivePays(@Param("now") LocalDateTime now,
	                                                 @Param("legacyCutoff") LocalDateTime legacyCutoff,
	                                                 @Param("limit") int limit);

	long countAttempts(@Param("bizBillNo") String bizBillNo,
	                   @Param("channelCode") String channelCode,
	                   @Param("beginTime") LocalDateTime beginTime,
	                   @Param("endTime") LocalDateTime endTime);

	long countFailedAttempts(@Param("bizBillNo") String bizBillNo,
	                         @Param("channelCode") String channelCode,
	                         @Param("beginTime") LocalDateTime beginTime,
	                         @Param("endTime") LocalDateTime endTime);

	int updateStatusAndTraceNo(@Param("payNo") String payNo,
	                           @Param("status") String status,
	                           @Param("nextAction") String nextAction,
	                           @Param("channelTraceNo") String channelTraceNo,
	                           @Param("redirectUrl") String redirectUrl,
	                           @Param("sceneParams") String sceneParams);

	int updateToSuccess(@Param("payNo") String payNo,
	                    @Param("paidAt") LocalDateTime paidAt,
	                    @Param("channelTraceNo") String channelTraceNo,
	                    @Param("redirectUrl") String redirectUrl,
	                    @Param("sceneParams") String sceneParams);

	int updateToFailed(@Param("payNo") String payNo,
	                   @Param("channelTraceNo") String channelTraceNo,
	                   @Param("failCode") String failCode,
	                   @Param("failMsg") String failMsg,
	                   @Param("redirectUrl") String redirectUrl,
	                   @Param("sceneParams") String sceneParams);

	int markRefundSuccess(@Param("payNo") String payNo);

	List<PlatformPayOrderDO> selectByQuery(@Param("q") PayOrderQueryCondition query);
}
