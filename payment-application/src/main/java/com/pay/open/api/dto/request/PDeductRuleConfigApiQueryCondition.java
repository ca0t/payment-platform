package com.pay.open.api.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PDeductRuleConfigApiQueryCondition {
	/**
	 * 通道编码
	 */
	private String channelCode;

	/**
	 * 日扣款次数上限
	 */
	private Integer dailyLimit;

	/**
	 * 日失败次数上限
	 */
	private Integer dailyFailLimit;

	/**
	 * 月扣款次数上限
	 */
	private Integer monthlyLimit;

	/**
	 * 月失败次数上限
	 */
	private Integer monthlyFailLimit;

	/**
	 * 是否支持强制扣款
	 */
	private Boolean supportForceDeduct;

	/**
	 * 更新人
	 */
	private String updatedBy;

	/**
	 * 更新时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
