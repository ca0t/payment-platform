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
public class PBindRouteConfigApiQueryCondition {
	/**
	 * 通道编码
	 */
	private String channelCode;

	/**
	 * 状态，1 表示启用
	 */
	private Integer status;

	/**
	 * 路由顺序，越小越靠前
	 */
	private Integer sort;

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
