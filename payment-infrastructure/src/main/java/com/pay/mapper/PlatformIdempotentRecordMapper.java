package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformIdempotentRecordDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PlatformIdempotentRecordMapper extends BaseMapper<PlatformIdempotentRecordDO> {
	default boolean existsByIdempotentKey(String key) {
		return selectById(key) != null;
	}

	/**
	 * INSERT IGNORE：并发重复插入时静默忽略
	 */
	int insertIgnore(PlatformIdempotentRecordDO record);
}
