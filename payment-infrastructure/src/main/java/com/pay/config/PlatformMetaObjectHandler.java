package com.pay.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 自动填充处理器。
 *
 * 说明：
 * - 统一为含有时间戳字段的实体在插入/更新时填充时间；
 * - 替代 Hibernate 的 {@code @CreationTimestamp} / {@code @UpdateTimestamp}；
 * - 使用前请确保实体字段使用 {@code @TableField(fill = FieldFill.INSERT)} 或
 *   {@code FieldFill.INSERT_UPDATE} 正确标注；
 * - 与业务解耦，不侵入具体实体逻辑。
 */
@RequiredArgsConstructor
public class PlatformMetaObjectHandler implements MetaObjectHandler {

	@Override
	public void insertFill(MetaObject metaObject) {
		// 插入时同时填充创建/更新时间（以及部分具备业务含义的时间字段）
		LocalDateTime now = LocalDateTime.now();
		// 有 createdAt 字段的表（INSERT 时填充）
		this.setFieldValByName("createdAt", now, metaObject);
		this.setFieldValByName("updatedAt", now, metaObject);
		this.setFieldValByName("receivedAt", now, metaObject);
		this.setFieldValByName("boundAt", now, metaObject);
	}

	@Override
	public void updateFill(MetaObject metaObject) {
		// 更新仅回写更新时间，避免误更新其他时间字段
		this.setFieldValByName("updatedAt", LocalDateTime.now(), metaObject);
	}
}
