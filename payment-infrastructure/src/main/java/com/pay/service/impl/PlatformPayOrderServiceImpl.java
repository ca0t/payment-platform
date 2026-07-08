package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.mapper.PlatformPayOrderMapper;
import com.pay.service.PlatformPayOrderService;
import com.pay.query.request.PayOrderQueryCondition;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PlatformPayOrderServiceImpl
		extends ServiceImpl<PlatformPayOrderMapper, PlatformPayOrderDO>
		implements PlatformPayOrderService {

	@Override
	public PlatformPayOrderDO selectByPayNoNullable(@Param("payNo") String payNo) {
		return baseMapper.selectByPayNoNullable(payNo);
	}

	@Override
	public PlatformPayOrderDO selectByPayNoForUpdateNullable(@Param("payNo") String payNo) {
		return baseMapper.selectByPayNoForUpdateNullable(payNo);
	}

	@Override
	public PlatformPayOrderDO selectByChannelTraceNoNullable(@Param("channelTraceNo") String channelTraceNo) {
		return baseMapper.selectByChannelTraceNoNullable(channelTraceNo);
	}

	@Override
	public List<PlatformPayOrderDO> selectByBizBillNo(@Param("bizBillNo") String bizBillNo) {
		return baseMapper.selectByBizBillNo(bizBillNo);
	}

	@Override
	public List<PlatformPayOrderDO> selectActiveByBizBillNo(@Param("bizBillNo") String bizBillNo) {
		return baseMapper.selectActiveByBizBillNo(bizBillNo);
	}

	@Override
	public List<PlatformPayOrderDO> selectExpiredActivePays(@Param("now") LocalDateTime now,
	                                                        @Param("legacyCutoff") LocalDateTime legacyCutoff,
	                                                        @Param("limit") int limit) {
		return baseMapper.selectExpiredActivePays(now, legacyCutoff, limit);
	}

	@Override
	public long countAttempts(@Param("bizBillNo") String bizBillNo,
	                          @Param("channelCode") String channelCode,
	                          @Param("beginTime") LocalDateTime beginTime,
	                          @Param("endTime") LocalDateTime endTime) {
		return baseMapper.countAttempts(bizBillNo, channelCode, beginTime, endTime);
	}

	@Override
	public long countFailedAttempts(@Param("bizBillNo") String bizBillNo,
	                                @Param("channelCode") String channelCode,
	                                @Param("beginTime") LocalDateTime beginTime,
	                                @Param("endTime") LocalDateTime endTime) {
		return baseMapper.countFailedAttempts(bizBillNo, channelCode, beginTime, endTime);
	}

	@Override
	public int updateStatusAndTraceNo(@Param("payNo") String payNo,
	                                  @Param("status") String status,
	                                  @Param("nextAction") String nextAction,
	                                  @Param("channelTraceNo") String channelTraceNo,
	                                  @Param("redirectUrl") String redirectUrl,
	                                  @Param("sceneParams") String sceneParams) {
		return baseMapper.updateStatusAndTraceNo(payNo, status, nextAction, channelTraceNo, redirectUrl, sceneParams);
	}

	@Override
	public int updateToSuccess(@Param("payNo") String payNo,
	                           @Param("paidAt") LocalDateTime paidAt,
	                           @Param("channelTraceNo") String channelTraceNo,
	                           @Param("redirectUrl") String redirectUrl,
	                           @Param("sceneParams") String sceneParams) {
		return baseMapper.updateToSuccess(payNo, paidAt, channelTraceNo, redirectUrl, sceneParams);
	}

	@Override
	public int updateToFailed(@Param("payNo") String payNo,
	                          @Param("channelTraceNo") String channelTraceNo,
	                          @Param("failCode") String failCode,
	                          @Param("failMsg") String failMsg,
	                          @Param("redirectUrl") String redirectUrl,
	                          @Param("sceneParams") String sceneParams) {
		return baseMapper.updateToFailed(payNo, channelTraceNo, failCode, failMsg, redirectUrl, sceneParams);
	}

	@Override
	public int markRefundSuccess(@Param("payNo") String payNo) {
		return baseMapper.markRefundSuccess(payNo);
	}

	@Override
	public List<PlatformPayOrderDO> selectByQuery(@Param("q") PayOrderQueryCondition query) {
		return baseMapper.selectByQuery(query);
	}
}
