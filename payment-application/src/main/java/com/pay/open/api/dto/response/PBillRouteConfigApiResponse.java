package com.pay.open.api.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PBillRouteConfigApiResponse{

	/**
	 * 自增主键
	 */
	private Long id;

	/**
	 * 账单类型
	 */
	private String billType;

	/**
	 * 账单类型描述
	 */
	private String billTypeDesc;

	/**
	 * 渠道编码
	 */
	private String channelCode;

	/**
	 * 排序，越小越靠前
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

	List<String> channelCodes;
}
