package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformBillPaymentSessionDO;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

public interface PlatformBillPaymentSessionService extends IService<PlatformBillPaymentSessionDO> {
	default Optional<PlatformBillPaymentSessionDO> selectByBizBillNo(String bizBillNo) {
		return Optional.ofNullable(getById(bizBillNo));
	}

	default boolean existsByBizBillNo(String bizBillNo) {
		return getById(bizBillNo) != null;
	}

	int accumulatePaidAmount(@Param("bizBillNo") String bizBillNo,
	                         @Param("delta") long delta,
	                         @Param("version") int version);

	int updateStatus(@Param("bizBillNo") String bizBillNo,
	                 @Param("status") BillPaymentSessionStatus status);
}
