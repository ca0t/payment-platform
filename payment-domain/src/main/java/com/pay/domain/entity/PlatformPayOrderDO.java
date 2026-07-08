package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.PayNextAction;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PaySource;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 支付记录 DO，保存单次支付请求的执行结果。
 */
@Data
@TableName("platform_pay_order")
public class PlatformPayOrderDO {
	/** 自增主键，用于稳定排序 */
	@TableId(type = IdType.AUTO)
	private Long id;
	/** 支付流水号 */
	private String payNo;
	/** 宿主侧本次支付动作唯一号（部分付款场景幂等依据） */
	private String bizPayNo;
	/** 业务账单号 */
	private String bizBillNo;
	/** 业务订单号 */
	private String bizOrderNo;
	/** 支付金额（单位：分） */
	private Long thisAmount;
	/** 支付渠道编码 */
	private String channelCode;
	/** 支付方式 */
	private PayMode payMode;
	/** 支付发起来源 */
	private PaySource paySource;
	/** 用户卡 ID */
	private Long userCardId;
	/** 用户 ID */
	private Long userId;
	/** 操作人 ID */
	private String operatorUserId;
	/** 备注 */
	private String remark;
	/** 支付状态 */
	private ChannelResult.Status status;
	/** 是否退款成功过 */
	private Boolean hasRefund;
	/**
	 * 前端下一步应执行的操作。
	 * 前端应直接依赖此字段驱动 UI，无需自行从 status 推断。
	 */
	private PayNextAction action;
	/** 是否强制扣款 */
	private Boolean forceDeduct;
	/** 渠道交易流水号 */
	private String channelTraceNo;
	/** 跳转支付场景下的目标地址 */
	private String redirectUrl;
	/** 支付场景参数，如 JSAPI 参数 */
	private String sceneParams;
	/** 异步通知地址 */
	private String notifyUrl;
	/** 超时关闭时间 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime expiredAt;
	/** 支付成功时间 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime paidAt;
	/** 失败代码 */
	private String failCode;
	/** 失败消息 */
	private String failMsg;
	/** 创建时间 */
	@TableField(fill = FieldFill.INSERT)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;
	/** 更新时间 */
	@TableField(fill = FieldFill.INSERT_UPDATE)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
