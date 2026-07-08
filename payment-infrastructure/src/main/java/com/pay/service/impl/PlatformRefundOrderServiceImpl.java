package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.mapper.PlatformRefundOrderMapper;
import com.pay.service.PlatformRefundOrderService;
import com.pay.query.request.RefundOrderQueryCondition;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlatformRefundOrderServiceImpl
		extends ServiceImpl<PlatformRefundOrderMapper, PlatformRefundOrderDO>
		implements PlatformRefundOrderService {

	@Override
	public PlatformRefundOrderDO selectByChannelTraceNoNullable(@Param("channelTraceNo") String channelTraceNo) {
		return baseMapper.selectByChannelTraceNoNullable(channelTraceNo);
	}

	@Override
	public List<PlatformRefundOrderDO> selectByPayNo(@Param("payNo") String payNo) {
		return baseMapper.selectByPayNo(payNo);
	}

	@Override
	public long sumRefundedAmount(@Param("payNo") String payNo) {
		return baseMapper.sumRefundedAmount(payNo);
	}

	@Override
	public boolean existsActiveByPayNo(@Param("payNo") String payNo) {
		return baseMapper.existsActiveByPayNo(payNo);
	}

	@Override
	public int updateStatus(@Param("refundNo") String refundNo,
	                        @Param("status") String status,
	                        @Param("nextAction") String nextAction,
	                        @Param("channelTraceNo") String channelTraceNo) {
		return baseMapper.updateStatus(refundNo, status, nextAction, channelTraceNo);
	}

	@Override
	public List<PlatformRefundOrderDO> selectByQuery(@Param("q") RefundOrderQueryCondition query) {
		return baseMapper.selectByQuery(query);
	}
}
