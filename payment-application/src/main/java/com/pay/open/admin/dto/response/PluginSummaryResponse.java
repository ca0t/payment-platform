package com.pay.open.admin.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 插件管理页摘要信息。
 */
@Data
@Builder
public class PluginSummaryResponse {

    private int totalPlugins;

    private int loadedPlugins;

    private int missingPlugins;

    private int registeredPlugins;

    private int manualAdapters;
}
