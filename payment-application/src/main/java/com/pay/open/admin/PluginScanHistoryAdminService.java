package com.pay.open.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.pay.open.admin.dto.PageResult;
import com.pay.open.admin.dto.request.PluginScanHistoryQuery;
import com.pay.open.admin.dto.response.PluginScanHistoryResponse;
import com.pay.domain.entity.PlatformPluginScanHistoryDO;
import com.pay.service.PlatformPluginScanHistoryService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PluginScanHistoryAdminService {

    private final PlatformPluginScanHistoryService platformPluginScanHistoryService;

    public PageResult<PluginScanHistoryResponse> pageQuery(PluginScanHistoryQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        LambdaQueryWrapper<PlatformPluginScanHistoryDO> wrapper = new LambdaQueryWrapper<PlatformPluginScanHistoryDO>()
                .eq(query.getStatus() != null, PlatformPluginScanHistoryDO::getStatus, query.getStatus());
        if (StringUtils.isNotBlank(query.getKeyword())) {
            wrapper.and(item -> item
                    .like(PlatformPluginScanHistoryDO::getScanBatchNo, query.getKeyword())
                    .or()
                    .like(PlatformPluginScanHistoryDO::getPluginDir, query.getKeyword())
                    .or()
                    .like(PlatformPluginScanHistoryDO::getMessage, query.getKeyword())
                    .or()
                    .like(PlatformPluginScanHistoryDO::getDetailLog, query.getKeyword()));
        }
        wrapper.last("ORDER BY id DESC");
        List<PlatformPluginScanHistoryDO> list = platformPluginScanHistoryService.list(wrapper);
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(), list.stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    private PluginScanHistoryResponse toResponse(PlatformPluginScanHistoryDO item) {
        return PluginScanHistoryResponse.builder()
                .id(item.getId())
                .scanBatchNo(item.getScanBatchNo())
                .pluginDir(item.getPluginDir())
                .scannedJarCount(item.getScannedJarCount())
                .loadedAdapterCount(item.getLoadedAdapterCount())
                .skippedJarCount(item.getSkippedJarCount())
                .failedJarCount(item.getFailedJarCount())
                .status(item.getStatus())
                .message(item.getMessage())
                .detailLog(item.getDetailLog())
                .durationMs(item.getDurationMs())
                .scannedAt(item.getScannedAt())
                .build();
    }
}
