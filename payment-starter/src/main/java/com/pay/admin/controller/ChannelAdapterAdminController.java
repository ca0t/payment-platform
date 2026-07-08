package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.admin.dto.request.ChannelAdapterRequest;
import com.pay.open.admin.dto.response.PluginSummaryResponse;
import com.pay.open.admin.ChannelAdapterAdminService;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import com.pay.plugin.PluginAdapterLoader;
import com.pay.plugin.PluginReloadResult;
import com.pay.plugin.PluginScanResult;
import com.pay.plugin.PluginUnloadResult;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/adapter")
@RequiredArgsConstructor
public class ChannelAdapterAdminController {

    private final ChannelAdapterAdminService channelAdapterAdminService;
    private final PluginAdapterLoader pluginAdapterLoader;

    @GetMapping
    public ApiResponse<List<PlatformChannelAdapterDO>> list() {
        return ApiResponse.ok(channelAdapterAdminService.listAll());
    }

    @GetMapping("/plugins")
    public ApiResponse<List<PlatformChannelAdapterDO>> listPlugins() {
        return ApiResponse.ok(channelAdapterAdminService.listPlugins());
    }

    @GetMapping("/plugins/summary")
    public ApiResponse<PluginSummaryResponse> pluginSummary() {
        return ApiResponse.ok(channelAdapterAdminService.pluginSummary());
    }

    @PostMapping
    public ApiResponse<Void> create(@Valid @RequestBody ChannelAdapterRequest req) {
        channelAdapterAdminService.create(req);
        return ApiResponse.ok();
    }

    @PostMapping("/plugins/scan")
    public ApiResponse<PluginScanResult> scanPlugins() {
        return ApiResponse.ok(pluginAdapterLoader.scanPlugins());
    }

    @PostMapping("/plugins/{adapterType}/unload")
    public ApiResponse<PluginUnloadResult> unloadPlugin(@PathVariable String adapterType) {
        return ApiResponse.ok(pluginAdapterLoader.unloadPlugin(adapterType));
    }

    @PostMapping("/plugins/{adapterType}/reload")
    public ApiResponse<PluginReloadResult> reloadPlugin(@PathVariable String adapterType) {
        return ApiResponse.ok(pluginAdapterLoader.reloadPlugin(adapterType));
    }
}
