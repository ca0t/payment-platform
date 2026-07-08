package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.dto.PageResult;
import com.pay.admin.dto.request.RefundOrderQuery;
import com.pay.open.admin.dto.response.RefundOrderDetailResponse;
import com.pay.open.admin.dto.response.RefundOrderResponse;
import com.pay.open.admin.RefundOrderAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/refund")
@RequiredArgsConstructor
public class RefundOrderAdminController {

    private final RefundOrderAdminService refundOrderAdminService;

    @GetMapping("/order")
    public ApiResponse<PageResult<RefundOrderResponse>> page(RefundOrderQuery query) {
        return ApiResponse.ok(refundOrderAdminService.pageQuery(query));
    }

    @GetMapping("/order/{refundNo}")
    public ApiResponse<RefundOrderDetailResponse> detail(@PathVariable String refundNo) {
        return ApiResponse.ok(refundOrderAdminService.detail(refundNo));
    }
}
