package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.dto.PageResult;
import com.pay.open.admin.dto.request.PluginScanHistoryQuery;
import com.pay.open.admin.dto.response.PluginScanHistoryResponse;
import com.pay.open.admin.PluginScanHistoryAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/plugin-history")
@RequiredArgsConstructor
public class PluginScanHistoryAdminController {

    private final PluginScanHistoryAdminService pluginScanHistoryAdminService;

    @GetMapping
    public ApiResponse<PageResult<PluginScanHistoryResponse>> page(PluginScanHistoryQuery query) {
        return ApiResponse.ok(pluginScanHistoryAdminService.pageQuery(query));
    }
}
