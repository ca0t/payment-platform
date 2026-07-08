package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.CompensationTaskStatus;
import com.pay.domain.enums.type.OpType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 补偿任务 DO，表示需要异步轮询或重试的通道结果查询任务。
 */
@Data
@TableName("platform_compensation_task")
public class PlatformCompensationTaskDO {
	/**
	 * 任务 ID，主键，由调用方传入
	 */
	@TableId(type = IdType.INPUT)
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
	private int retryCount;

	/**
	 * 最大重试次数
	 */
	private int maxRetry;

	/**
	 * 任务状态
	 */
	private CompensationTaskStatus status;

	/**
	 * 创建时间，插入时自动填充
	 */
	@TableField(fill = FieldFill.INSERT)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;

	/**
	 * 更新时间，插入和更新时自动填充
	 */
	@TableField(fill = FieldFill.INSERT_UPDATE)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
