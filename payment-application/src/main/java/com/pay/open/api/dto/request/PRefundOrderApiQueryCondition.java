package com.pay.open.api.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.RefundNextAction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PRefundOrderApiQueryCondition {
	/**
	 * 退款单号
	 */
	private String refundNo;

	/**
	 * 支付单号
	 */
	private String payNo;

	/**
	 * 退款金额（单位：分）
	 */
	private Long refundAmount;

	/**
	 * 渠道编码
	 */
	private String channelCode;

	/**
	 * 退款状态
	 */
	private ChannelResult.Status status;

	/**
	 * 前端下一步应执行的操作。
	 * 前端应直接依赖此字段驱动 UI，无需自行从 status 推断。
	 */
	private RefundNextAction action;

	/**
	 * 渠道流水号
	 */
	private String channelTraceNo;

	/**
	 * 退款原因
	 */
	private String refundReason;

	/**
	 * 创建时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;

	/**
	 * 更新时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
