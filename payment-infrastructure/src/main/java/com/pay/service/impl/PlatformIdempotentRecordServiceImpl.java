package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformIdempotentRecordDO;
import com.pay.mapper.PlatformIdempotentRecordMapper;
import com.pay.service.PlatformIdempotentRecordService;
import org.springframework.stereotype.Service;

@Service
public class PlatformIdempotentRecordServiceImpl
		extends ServiceImpl<PlatformIdempotentRecordMapper, PlatformIdempotentRecordDO>
		implements PlatformIdempotentRecordService {

	@Override
	public int insertIgnore(PlatformIdempotentRecordDO record) {
		return baseMapper.insertIgnore(record);
	}
}
