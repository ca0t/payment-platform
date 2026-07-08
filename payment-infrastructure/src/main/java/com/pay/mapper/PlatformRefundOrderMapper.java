package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.query.request.RefundOrderQueryCondition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PlatformRefundOrderMapper extends BaseMapper<PlatformRefundOrderDO> {
	default Optional<PlatformRefundOrderDO> selectByRefundNo(String refundNo) {
		return Optional.ofNullable(selectById(refundNo));
	}

	default Optional<PlatformRefundOrderDO> selectByChannelTraceNo(String channelTraceNo) {
		return Optional.ofNullable(selectByChannelTraceNoNullable(channelTraceNo));
	}

	PlatformRefundOrderDO selectByChannelTraceNoNullable(@Param("channelTraceNo") String channelTraceNo);

	List<PlatformRefundOrderDO> selectByPayNo(@Param("payNo") String payNo);

	/**
	 * 查询同一 payNo 下所有「非失败」退款单的已退款总额（分）。
	 * 用于部分退款的累计校验，防止超额退款。
	 * 状态为 FAILED 的退款单不计入（通道明确拒绝，不占退款额度）。
	 */
	long sumRefundedAmount(@Param("payNo") String payNo);

	/**
	 * 判断同一 payNo 下是否存在「进行中」的退款单（INIT / PROCESSING）。
	 * 用于退款防重，避免并发提交多笔退款。
	 */
	boolean existsActiveByPayNo(@Param("payNo") String payNo);

	int updateStatus(@Param("refundNo") String refundNo,
	                 @Param("status") String status,
	                 @Param("nextAction") String nextAction,
	                 @Param("channelTraceNo") String channelTraceNo);

	List<PlatformRefundOrderDO> selectByQuery(@Param("q") RefundOrderQueryCondition query);
}
