package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.BindNextAction;
import com.pay.domain.enums.mode.BindMode;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户绑卡订单 DO，记录某个通道上的一次绑卡尝试。
 */
@Data
@TableName("platform_bind_order")
public class PlatformBindOrderDO {
	/**
	 * 绑卡订单号 (主键)
	 */
	@TableId(type = IdType.INPUT)
	private String bindOrderNo;

	/**
	 * 用户 ID
	 */
	private Long userId;

	/**
	 * 所属绑卡组号
	 */
	private String groupNo;

	/**
	 * 渠道编码
	 */
	private String channelCode;

	/**
	 * 绑定模式
	 */
	private BindMode bindMode;

	/**
	 * 路由顺序
	 */
	private Integer routeIndex;

	/**
	 * 订单状态
	 */
	private ChannelResult.Status status;

	/**
	 * 前端下一步应执行的操作。
	 * 前端应直接依赖此字段驱动 UI，无需自行从 status 推断。
	 */
	private BindNextAction action;

	/**
	 * 渠道流水号
	 */
	private String channelTraceNo;

	/**
	 * 跳转绑卡场景下的目标地址
	 */
	private String redirectUrl;

	/**
	 * 绑卡场景参数
	 */
	private String sceneParams;

	/**
	 * 脱敏的卡号
	 */
	private String bankCardNoMask;

	/**
	 * 卡类型
	 */
	private String cardType;

	/**
	 * 授权码
	 */
	private String authCode;

	/**
	 * 失败原因
	 */
	private String failReason;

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
