package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 幂等记录 DO，用于防止同一业务请求重复处理。
 */
@Data
@TableName("platform_idempotent_record")
public class PlatformIdempotentRecordDO {
	/**
	 * 幂等键，作为主键
	 */
	@TableId(value = "idempotent_key", type = IdType.INPUT)
	private String idempotentKey;

	/**
	 * 业务单号
	 */
	private String bizNo;

	/**
	 * 创建时间
	 */
	@TableField(fill = FieldFill.INSERT)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;
}
