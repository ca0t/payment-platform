package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.BindNextAction;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.type.CardType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BindOrderResponse {
	private String bindOrderNo;
	private Long userId;
	private String groupNo;
	private String channelCode;
	private BindMode bindMode;
	private Integer routeIndex;
	private ChannelResult.Status status;
	private BindNextAction nextAction;
	private String channelTraceNo;
	private String bankCardNoMask;
	private CardType cardType;
	private String authCode;
	private String failReason;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
