package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 代付配置 DO，保存代付业务所需的渠道配置键。
 */
@Data
@TableName("platform_payout_config")
public class PlatformPayoutConfigDO {
	/**
	 * 配置主键
	 */
	@TableId(value = "config_key", type = IdType.INPUT)
	private String configKey;

	/**
	 * 渠道编码
	 */
	private String channelCode;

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
