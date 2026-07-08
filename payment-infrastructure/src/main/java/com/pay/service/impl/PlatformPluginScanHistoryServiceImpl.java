package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformPluginScanHistoryDO;
import com.pay.mapper.PlatformPluginScanHistoryMapper;
import com.pay.service.PlatformPluginScanHistoryService;
import org.springframework.stereotype.Service;

@Service
public class PlatformPluginScanHistoryServiceImpl
		extends ServiceImpl<PlatformPluginScanHistoryMapper, PlatformPluginScanHistoryDO>
		implements PlatformPluginScanHistoryService {
}
