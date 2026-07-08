package com.pay.admin.controller;

import com.google.common.collect.ImmutableMap;
import com.pay.open.admin.dto.ApiResponse;
import com.pay.admin.dto.request.RouteConfigRequest;
import com.pay.open.admin.dto.response.BindRouteConfigResponse;
import com.pay.open.admin.dto.response.RouteConfigResponse;
import com.pay.open.admin.RouteAdminService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api")
@RequiredArgsConstructor
public class RouteAdminController {

    private final RouteAdminService routeAdminService;

    // ─── 账单路由规则 ──────────────────────────────────────────────────

    @GetMapping("/route")
    public ApiResponse<List<RouteConfigResponse>> listRoutes() {
        return ApiResponse.ok(routeAdminService.listRoutes());
    }

    @PostMapping("/route")
    public ApiResponse<Void> createRoute(@RequestBody RouteConfigRequest req) {
        routeAdminService.createRoute(req.getBillType(), req.getBillTypeDesc(), req.resolveRouteItems(), "admin");
        return ApiResponse.ok();
    }

    @PutMapping("/route/{billType}")
    public ApiResponse<Void> updateRoute(@PathVariable String billType,
                                         @RequestBody RouteConfigRequest req) {
        routeAdminService.updateRoute(billType, req.getBillTypeDesc(), req.resolveRouteItems(), "admin");
        return ApiResponse.ok();
    }

    @DeleteMapping("/route/{billType}")
    public ApiResponse<Void> deleteRoute(@PathVariable String billType) {
        routeAdminService.deleteRoute(billType);
        return ApiResponse.ok();
    }

    // ─── 绑卡路由规则 ──────────────────────────────────────────────────

    @GetMapping("/bind-route")
    public ApiResponse<List<BindRouteConfigResponse>> listBindRoutes() {
        return ApiResponse.ok(routeAdminService.listBindRoutes());
    }

    @PostMapping("/bind-route")
    public ApiResponse<Void> createBindRoute(@RequestBody BindRouteRequest req) {
        routeAdminService.createBindRoute(req.getChannelCode(), "admin");
        return ApiResponse.ok();
    }

    @PutMapping("/bind-route/{channelCode}/enable")
    public ApiResponse<Void> enableBindRoute(@PathVariable String channelCode) {
        routeAdminService.updateBindRouteStatus(channelCode, true, "admin");
        return ApiResponse.ok();
    }

    @PutMapping("/bind-route/{channelCode}/disable")
    public ApiResponse<Void> disableBindRoute(@PathVariable String channelCode) {
        routeAdminService.updateBindRouteStatus(channelCode, false, "admin");
        return ApiResponse.ok();
    }

    @PutMapping("/bind-route/sort")
    public ApiResponse<Void> sortBindRoutes(@RequestBody BindRouteSortRequest req) {
        routeAdminService.sortBindRoutes(req.getChannelCodes(), "admin");
        return ApiResponse.ok();
    }

    @DeleteMapping("/bind-route/{channelCode}")
    public ApiResponse<Void> deleteBindRoute(@PathVariable String channelCode) {
        routeAdminService.deleteBindRoute(channelCode);
        return ApiResponse.ok();
    }



    // ─── 全局代付通道 ──────────────────────────────────────────────────

    @GetMapping("/payout/config")
    public ApiResponse<Map<String, String>> getPayoutConfig() {
        return ApiResponse.ok(ImmutableMap.of("channelCode",
                routeAdminService.getPayoutChannel() != null
                        ? routeAdminService.getPayoutChannel() : ""));
    }

    @PutMapping("/payout/config")
    public ApiResponse<Void> updatePayoutConfig(@RequestBody RouteConfigRequest req) {
        routeAdminService.updatePayoutChannel(req.getChannelCode(), "admin");
        return ApiResponse.ok();
    }

    // ─── DTO ──────────────────────────────────────────────────────────

    @Data
    public static class BindRouteRequest {
        @NotBlank
        private String channelCode;
    }

    @Data
    public static class BindRouteSortRequest {
        @NotEmpty
        private List<String> channelCodes = Collections.emptyList();
    }
}
