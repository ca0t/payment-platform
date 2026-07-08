package com.pay.admin.controller;

import com.google.common.collect.ImmutableMap;
import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.dto.PageResult;
import com.pay.admin.dto.request.CompensationQuery;
import com.pay.open.admin.dto.response.CompensationTaskResponse;
import com.pay.open.admin.CompensationAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/compensation")
@RequiredArgsConstructor
public class CompensationAdminController {

    private final CompensationAdminService compensationAdminService;

    @GetMapping
    public ApiResponse<PageResult<CompensationTaskResponse>> page(CompensationQuery query) {
        return ApiResponse.ok(compensationAdminService.pageQuery(query));
    }

    @PostMapping("/{taskId}/retry")
    public ApiResponse<String> retry(@PathVariable String taskId) {
        return ApiResponse.ok(compensationAdminService.retryTask(taskId));
    }

    @PostMapping("/retry-exhausted")
    public ApiResponse<Map<String, Integer>> retryAllExhausted() {
        int count = compensationAdminService.resetExhausted();
        return ApiResponse.ok(ImmutableMap.of("resetCount", count));
    }
}
