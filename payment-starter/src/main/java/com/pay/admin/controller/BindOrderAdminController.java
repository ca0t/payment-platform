package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.dto.PageResult;
import com.pay.admin.dto.request.BindOrderQuery;
import com.pay.open.admin.dto.response.BindOrderResponse;
import com.pay.open.admin.BindOrderAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/bind")
@RequiredArgsConstructor
public class BindOrderAdminController {

    private final BindOrderAdminService bindOrderAdminService;

    @GetMapping("/record")
    public ApiResponse<PageResult<BindOrderResponse>> page(BindOrderQuery query) {
        return ApiResponse.ok(bindOrderAdminService.pageQuery(query));
    }

    @GetMapping("/record/{bindOrderNo}")
    public ApiResponse<BindOrderResponse> detail(@PathVariable String bindOrderNo) {
        return ApiResponse.ok(bindOrderAdminService.detail(bindOrderNo));
    }
}
