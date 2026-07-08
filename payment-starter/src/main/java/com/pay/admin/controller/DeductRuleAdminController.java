package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.admin.dto.request.DeductRuleConfigRequest;
import com.pay.open.admin.dto.response.DeductRuleConfigResponse;
import com.pay.open.admin.DeductRuleAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/deduct-rule")
@RequiredArgsConstructor
public class DeductRuleAdminController {

    private final DeductRuleAdminService deductRuleAdminService;

    @GetMapping
    public ApiResponse<List<DeductRuleConfigResponse>> listRules() {
        return ApiResponse.ok(deductRuleAdminService.listRules());
    }

    @PostMapping
    public ApiResponse<Void> createRule(@RequestBody DeductRuleConfigRequest request) {
        deductRuleAdminService.upsertRule(request, "admin");
        return ApiResponse.ok();
    }

    @PutMapping("/{channelCode}")
    public ApiResponse<Void> updateRule(@PathVariable String channelCode,
                                        @RequestBody DeductRuleConfigRequest request) {
        request.setChannelCode(channelCode);
        deductRuleAdminService.upsertRule(request, "admin");
        return ApiResponse.ok();
    }

    @DeleteMapping("/{channelCode}")
    public ApiResponse<Void> deleteRule(@PathVariable String channelCode) {
        deductRuleAdminService.deleteRule(channelCode);
        return ApiResponse.ok();
    }
}
