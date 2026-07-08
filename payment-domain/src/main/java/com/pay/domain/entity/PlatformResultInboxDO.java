package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.status.ResultInboxConsumeStatus;
import com.pay.domain.enums.type.OpType;
import com.pay.domain.enums.type.ResultInboxSourceType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 结果收件箱 DO，统一承接回调、查询结果和待消费事件。
 */
@Data
@TableName("platform_result_inbox")
public class PlatformResultInboxDO {

	/**
	 * 事件唯一标识
	 */
	@TableId(type = IdType.INPUT)
	private String eventId;

	/**
	 * 事件来源类型
	 */
	private ResultInboxSourceType sourceType;

	/**
	 * 来源侧唯一键
	 */
	private String sourceKey;

	/**
	 * 来源引用信息
	 */
	private String sourceRef;

	/**
	 * 操作类型
	 */
	private OpType opType;

	/**
	 * 通道编码
	 */
	private String channelCode;

	/**
	 * 通道流水号
	 */
	private String channelTraceNo;

	/**
	 * 关联业务单号
	 */
	private String bizNo;

	/**
	 * 标准化结果状态
	 */
	private ChannelResult.Status resultStatus;

	/**
	 * 原始载荷 JSON
	 */
	private String payloadJson;

	/**
	 * 幂等去重键
	 */
	private String dedupeKey;

	/**
	 * 消费状态
	 */
	private ResultInboxConsumeStatus consumeStatus;

	/**
	 * 最早可消费时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime availableAt;

	/**
	 * 当前重试次数
	 */
	private Integer retryCount;

	/**
	 * 最大重试次数
	 */
	private Integer maxRetry;

	/**
	 * 当前认领处理节点
	 */
	private String claimedBy;

	/**
	 * 认领过期时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime claimUntil;

	/**
	 * 最近一次消费错误
	 */
	private String lastError;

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
