package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.dto.PageResult;
import com.pay.admin.dto.request.PayoutOrderQuery;
import com.pay.open.admin.dto.response.PayoutOrderDetailResponse;
import com.pay.open.admin.dto.response.PayoutOrderResponse;
import com.pay.open.admin.PayoutOrderAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/payout")
@RequiredArgsConstructor
public class PayoutOrderAdminController {

    private final PayoutOrderAdminService payoutOrderAdminService;

    @GetMapping("/order")
    public ApiResponse<PageResult<PayoutOrderResponse>> page(PayoutOrderQuery query) {
        return ApiResponse.ok(payoutOrderAdminService.pageQuery(query));
    }

    @GetMapping("/order/{payoutNo}")
    public ApiResponse<PayoutOrderDetailResponse> detail(@PathVariable String payoutNo) {
        return ApiResponse.ok(payoutOrderAdminService.detail(payoutNo));
    }
}
