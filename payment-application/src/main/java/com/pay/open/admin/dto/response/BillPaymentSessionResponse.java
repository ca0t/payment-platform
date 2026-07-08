package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BillPaymentSessionResponse {
	private String bizBillNo;
	private Long userId;
	private Long totalAmount;
	private Long paidAmount;
	private BillPaymentSessionStatus status;
	private int version;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
