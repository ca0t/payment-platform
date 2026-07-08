package com.pay.open.admin.dto.response;

import com.pay.domain.enums.status.PluginScanStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class PluginScanHistoryResponse {

    private Long id;

    private String scanBatchNo;

    private String pluginDir;

    private Integer scannedJarCount;

    private Integer loadedAdapterCount;

    private Integer skippedJarCount;

    private Integer failedJarCount;

    private PluginScanStatus status;

    private String message;

    private String detailLog;

    private Integer durationMs;

    private LocalDateTime scannedAt;
}
