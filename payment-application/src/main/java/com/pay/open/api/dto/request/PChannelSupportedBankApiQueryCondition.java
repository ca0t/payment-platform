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
public class PChannelSupportedBankApiQueryCondition {
	/**
	 * 自增主键
	 */
	private Long id;

	/**
	 * 通道编码
	 */
	private String channelCode;

	/**
	 * 银行名称
	 */
	private String bankName;

	/**
	 * 银行编码
	 */
	private String bankCode;

	/**
	 * 银行简称
	 */
	private String bankShortName;

	/**
	 * 支持类型
	 */
	private String supportType;

	/**
	 * 状态，1 表示启用
	 */
	private Integer status;

	/**
	 * 备注
	 */
	private String remark;

	/**
	 * 更新人
	 */
	private String updatedBy;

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
