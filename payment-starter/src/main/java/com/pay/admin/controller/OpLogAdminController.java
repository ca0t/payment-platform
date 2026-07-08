package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.dto.PageResult;
import com.pay.admin.dto.request.OpLogQuery;
import com.pay.open.admin.dto.response.EnumOptionResponse;
import com.pay.open.admin.dto.response.OpLogResponse;
import com.pay.open.admin.OpLogAdminService;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/oplog")
@RequiredArgsConstructor
public class OpLogAdminController {

    private final OpLogAdminService opLogAdminService;

    @GetMapping
    public ApiResponse<PageResult<OpLogResponse>> page(OpLogQuery query) {
        return ApiResponse.ok(opLogAdminService.pageQuery(query));
    }

    @GetMapping("/{id}")
    public ApiResponse<OpLogResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(opLogAdminService.detail(id));
    }

    @GetMapping("/opLogSourceMode")
    public ApiResponse<List<EnumOptionResponse>> opLogSourceMode() {
        return ApiResponse.ok(Arrays.stream(OpLogSourceMode.values())
                .map(item -> new EnumOptionResponse(item.name(), item.getDesc()))
                .collect(Collectors.toList()));
    }

    @GetMapping("/OpLogType")
    public ApiResponse<List<EnumOptionResponse>> opLogType() {
        return ApiResponse.ok(Arrays.stream(OpLogType.values())
                .map(item -> new EnumOptionResponse(item.name(), item.getDesc()))
                .collect(Collectors.toList()));
    }
}
