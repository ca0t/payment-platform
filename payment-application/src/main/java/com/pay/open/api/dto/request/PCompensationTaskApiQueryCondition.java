package com.pay.open.api.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.CompensationTaskStatus;
import com.pay.domain.enums.type.OpType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PCompensationTaskApiQueryCondition {
	/**
	 * 任务 ID，主键，由调用方传入
	 */
	private String taskId;

	/**
	 * 业务单号
	 */
	private String bizNo;

	/**
	 * 操作类型
	 */
	private OpType opType;

	/**
	 * 渠道编码
	 */
	private String channelCode;

	/**
	 * 渠道流水号
	 */
	private String channelTraceNo;

	/**
	 * 下次查询时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime nextQueryTime;

	/**
	 * 当前重试次数
	 */
	private Integer retryCount;

	/**
	 * 最大重试次数
	 */
	private Integer maxRetry;

	/**
	 * 任务状态
	 */
	private CompensationTaskStatus status;

	/**
	 * 创建时间，插入时自动填充
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;

	/**
	 * 更新时间，插入和更新时自动填充
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
