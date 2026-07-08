package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.PluginScanStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 插件扫描历史记录。
 */
@Data
@TableName("platform_plugin_scan_history")
public class PlatformPluginScanHistoryDO {

    @TableId(type = IdType.AUTO)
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

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scannedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
