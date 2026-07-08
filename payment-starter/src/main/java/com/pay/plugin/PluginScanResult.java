package com.pay.plugin;

import com.pay.domain.enums.status.PluginScanStatus;
import lombok.Builder;
import lombok.Value;

/**
 * 插件扫描结果。
 *
 * <p>用于前端或调用方展示一次扫描批次的统计与详情信息。</p>
 */
@Value
@Builder
public class PluginScanResult {
    /** 本次扫描是否实际启用（可能因配置被关闭） */
    boolean enabled;
    /** 扫描批次号，用于和历史记录关联 */
    String scanBatchNo;
    /** 插件目录的绝对路径 */
    String pluginDir;
    /** 扫描到的 jar 数量 */
    int scannedJarCount;
    /** 成功装载/更新的适配器数量（非 jar 数） */
    int loadedAdapterCount;
    /** 因指纹一致等原因跳过处理的 jar 数量 */
    int skippedJarCount;
    /** 处理失败的 jar 数量 */
    int failedJarCount;
    /** 人类可读的结果摘要 */
    String message;
    /** 逐条明细日志（换行分隔） */
    String detailLog;
    /** 结果状态：SUCCESS/PARTIAL/FAILED/DISABLED */
    PluginScanStatus status;
    /** 扫描耗时（毫秒） */
    Integer durationMs;
}
