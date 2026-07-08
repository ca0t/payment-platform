package com.pay.open.command.result.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.type.OpType;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

/**
 * 交易结果通知。
 */
@Value
@Builder
public class ApiPlatformResultNotification {

	String bizNo;
	OpType opType;
	String channelCode;
	String channelTraceNo;

	/**
	 * 本次通道结果：SUCCESS / FAILED / PROCESSING。
	 */
	ChannelResult.Status resultStatus;
	ChannelResult.Action action;
	String failCode;
	String failMsg;
	Object rawResponse;

	/**
	 * 本次结果是否推动本地业务状态变化。
	 */
	boolean stateChanged;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	LocalDateTime notifiedAt;
}
