package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformBillPaymentSessionDO;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import com.pay.mapper.PlatformBillPaymentSessionMapper;
import com.pay.service.PlatformBillPaymentSessionService;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

@Service
public class PlatformBillPaymentSessionServiceImpl
		extends ServiceImpl<PlatformBillPaymentSessionMapper, PlatformBillPaymentSessionDO>
		implements PlatformBillPaymentSessionService {

	@Override
	public int accumulatePaidAmount(@Param("bizBillNo") String bizBillNo,
	                                @Param("delta") long delta,
	                                @Param("version") int version) {
		return baseMapper.accumulatePaidAmount(bizBillNo, delta, version);
	}

	@Override
	public int updateStatus(@Param("bizBillNo") String bizBillNo,
	                        @Param("status") BillPaymentSessionStatus status) {
		return baseMapper.updateStatus(bizBillNo, status);
	}
}
