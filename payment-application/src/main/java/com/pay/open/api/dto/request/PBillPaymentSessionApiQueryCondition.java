package com.pay.open.api.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PBillPaymentSessionApiQueryCondition{
	private String bizBillNo;

	/**
	 * 用户 ID
	 */
	private Long userId;

	/**
	 * 总金额 (单位：分)
	 */
	private Long totalAmount;

	/**
	 * 已支付金额 (单位：分)
	 */
	private Long paidAmount;

	/**
	 * 支付状态
	 */
	private BillPaymentSessionStatus status;

	/**
	 * 版本号 (乐观锁)
	 */
	private int version;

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
