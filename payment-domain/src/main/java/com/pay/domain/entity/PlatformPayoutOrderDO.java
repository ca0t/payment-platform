package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 代付订单 DO，表示一笔出款申请及其处理状态。
 */
@Data
@TableName("platform_payout_order")
public class PlatformPayoutOrderDO {
	/**
	 * 出款单号，主键，由外部输入
	 */
	@TableId(type = IdType.INPUT)
	private String payoutNo;

	/**
	 * 业务订单号
	 */
	private String bizOrderNo;

	/**
	 * 同一业务订单下的尝试序号，从 1 开始递增。
	 */
	private Integer attemptNo;

	/**
	 * 用户 ID
	 */
	private Long userId;

	/**
	 * 打款银行卡 ID
	 */
	private Long bankCardId;

	/**
	 * 银行卡号（加密存储）
	 */
	private String bankCardNoEnc;

	/**
	 * 出款金额（单位：分）
	 */
	private Long amount;

	/**
	 * 渠道编码
	 */
	private String channelCode;

	/**
	 * 出款状态
	 */
	private ChannelResult.Status status;

	/**
	 * 渠道流水号
	 */
	private String channelTraceNo;

	/**
	 * 结算时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime settledAt;

	/**
	 * 失败代码
	 */
	private String failCode;

	/**
	 * 失败消息
	 */
	private String failMsg;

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
