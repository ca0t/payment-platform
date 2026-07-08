package com.pay.open.command.result.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

/**
 * 补偿查询结果通知。
 */
@Value
@Builder
public class ApiCompensationResultNotification {

	String taskId;
	String bizNo;
	String opType;
	String channelCode;
	String channelTraceNo;
	Integer retryCount;
	Integer maxRetry;

	/**
	 * 补偿任务状态：DONE / PENDING / EXHAUSTED。
	 */
	String taskStatus;

	/**
	 * 本次通道查询结果：SUCCESS / FAILED / PROCESSING。
	 */
	ChannelResult.Status resultStatus;
	ChannelResult.Action action;
	String failCode;
	String failMsg;
	Object rawResponse;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	LocalDateTime nextQueryTime;

	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	LocalDateTime notifiedAt;
}
