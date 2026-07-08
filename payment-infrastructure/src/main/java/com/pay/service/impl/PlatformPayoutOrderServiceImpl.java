package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformPayoutOrderDO;
import com.pay.mapper.PlatformPayoutOrderMapper;
import com.pay.service.PlatformPayoutOrderService;
import com.pay.query.request.PayoutOrderQueryCondition;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlatformPayoutOrderServiceImpl
		extends ServiceImpl<PlatformPayoutOrderMapper, PlatformPayoutOrderDO>
		implements PlatformPayoutOrderService {

	@Override
	public PlatformPayoutOrderDO selectByBizOrderNoNullable(@Param("bizOrderNo") String bizOrderNo) {
		return baseMapper.selectByBizOrderNoNullable(bizOrderNo);
	}

	@Override
	public PlatformPayoutOrderDO selectByChannelTraceNoNullable(@Param("channelTraceNo") String channelTraceNo) {
		return baseMapper.selectByChannelTraceNoNullable(channelTraceNo);
	}

	@Override
	public int updateStatus(@Param("payoutNo") String payoutNo,
	                        @Param("status") String status,
	                        @Param("channelTraceNo") String channelTraceNo,
	                        @Param("failCode") String failCode,
	                        @Param("failMsg") String failMsg) {
		return baseMapper.updateStatus(payoutNo, status, channelTraceNo, failCode, failMsg);
	}

	@Override
	public List<PlatformPayoutOrderDO> selectByQuery(@Param("q") PayoutOrderQueryCondition query) {
		return baseMapper.selectByQuery(query);
	}
}
