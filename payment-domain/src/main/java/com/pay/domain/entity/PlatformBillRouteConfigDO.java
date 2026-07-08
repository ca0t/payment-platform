package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账单路由配置 DO，定义账单类型对应的支付通道顺序。
 */
@Data
@TableName("platform_bill_route_config")
public class PlatformBillRouteConfigDO {

	/**
	 * 自增主键
	 */
	@TableId(type = IdType.AUTO)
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
	@TableField(fill = FieldFill.INSERT_UPDATE)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
