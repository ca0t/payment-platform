package com.pay.open.api.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.PluginScanStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PPluginScanHistoryApiQueryCondition {
	/**
	 * 自增主键
	 */
	private Long id;

	/**
	 * 扫描批次号
	 */
	private String scanBatchNo;

	/**
	 * 插件目录
	 */
	private String pluginDir;

	/**
	 * 扫描到的 jar 数量
	 */
	private Integer scannedJarCount;

	/**
	 * 成功加载的适配器数量
	 */
	private Integer loadedAdapterCount;

	/**
	 * 跳过的 jar 数量
	 */
	private Integer skippedJarCount;

	/**
	 * 失败的 jar 数量
	 */
	private Integer failedJarCount;

	/**
	 * 扫描状态
	 */
	private PluginScanStatus status;

	/**
	 * 简要信息
	 */
	private String message;

	/**
	 * 详细日志
	 */
	private String detailLog;

	/**
	 * 扫描耗时（毫秒）
	 */
	private Integer durationMs;

	/**
	 * 扫描时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime scannedAt;

	/**
	 * 创建时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;
}
