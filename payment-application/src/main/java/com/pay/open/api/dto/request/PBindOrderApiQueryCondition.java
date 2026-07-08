package com.pay.open.api.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.BindNextAction;
import com.pay.domain.enums.mode.BindMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PBindOrderApiQueryCondition {
	/**
	 * 绑卡订单号 (主键)
	 */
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
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;

	/**
	 * 更新时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
