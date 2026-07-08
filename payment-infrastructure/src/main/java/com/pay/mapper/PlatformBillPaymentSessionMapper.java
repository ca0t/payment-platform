package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformBillPaymentSessionDO;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface PlatformBillPaymentSessionMapper extends BaseMapper<PlatformBillPaymentSessionDO> {
	default Optional<PlatformBillPaymentSessionDO> selectByBizBillNo(String bizBillNo) {
		return Optional.ofNullable(selectById(bizBillNo));
	}

	default boolean existsByBizBillNo(String bizBillNo) {
		return selectById(bizBillNo) != null;
	}

	/**
	 * 乐观锁 CAS：version 匹配才更新，返回影响行数（0=冲突需重试）
	 */
	int accumulatePaidAmount(@Param("bizBillNo") String bizBillNo,
	                         @Param("delta") long delta,
	                         @Param("version") int version);

	int updateStatus(@Param("bizBillNo") String bizBillNo,
	                 @Param("status") BillPaymentSessionStatus status);
}
