package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账单支付会话 DO，对应一张业务账单的累计支付进度。
 */
@Data
@TableName("platform_bill_payment_session")
public class PlatformBillPaymentSessionDO {
	/**
	 * 业务账单号 (主键)
	 */
	@TableId(type = IdType.INPUT)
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
	@TableField(fill = FieldFill.INSERT)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;

	/**
	 * 更新时间
	 */
	@TableField(fill = FieldFill.INSERT_UPDATE)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
