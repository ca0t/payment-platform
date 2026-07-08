package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PaySource;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PayOrderResponse {
	private Long id;
	private String payNo;
	private String bizBillNo;
	private String bizOrderNo;
	private Long thisAmount;
	private String channelCode;
	private PayMode payMode;
	private PaySource paySource;
	private Long userCardId;
	private String operatorUserId;
	private String remark;
	private ChannelResult.Status status;
	/**
	 * 是否退款成功过
	 */
	private Boolean hasRefund;
	private Boolean forceDeduct;
	private String channelTraceNo;
	private String notifyUrl;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime paidAt;
	private String failCode;
	private String failMsg;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
