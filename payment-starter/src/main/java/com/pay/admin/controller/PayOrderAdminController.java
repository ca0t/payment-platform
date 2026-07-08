package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.dto.PageResult;
import com.pay.admin.dto.request.PayOrderQuery;
import com.pay.open.admin.dto.response.BillPaymentSessionResponse;
import com.pay.open.admin.dto.response.PayOrderResponse;
import com.pay.open.admin.dto.response.PayOrderDetailResponse;
import com.pay.open.admin.PayOrderAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/pay")
@RequiredArgsConstructor
public class PayOrderAdminController {

    private final PayOrderAdminService payOrderAdminService;

    @GetMapping("/record")
    public ApiResponse<PageResult<PayOrderResponse>> page(PayOrderQuery query) {
        return ApiResponse.ok(payOrderAdminService.pageQuery(query));
    }

    @GetMapping("/record/{payNo}")
    public ApiResponse<PayOrderDetailResponse> detail(@PathVariable String payNo) {
        return ApiResponse.ok(payOrderAdminService.detail(payNo));
    }

    @GetMapping("/session/{bizBillNo}")
    public ApiResponse<BillPaymentSessionResponse> sessionDetail(@PathVariable String bizBillNo) {
        return ApiResponse.ok(payOrderAdminService.sessionDetail(bizBillNo));
    }

    @PostMapping("/session/{bizBillNo}/allow-repeat-pay")
    public ApiResponse<BillPaymentSessionResponse> allowRepeatPay(@PathVariable String bizBillNo) {
        return ApiResponse.ok(payOrderAdminService.allowRepeatPay(bizBillNo));
    }
}
