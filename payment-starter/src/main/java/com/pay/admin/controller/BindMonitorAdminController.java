package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.dto.PageResult;
import com.pay.admin.dto.request.BindGroupFlowQuery;
import com.pay.admin.dto.request.BindGroupQuery;
import com.pay.open.admin.dto.response.BindCardGroupResponse;
import com.pay.open.admin.dto.response.BindGroupFlowDetailResponse;
import com.pay.open.admin.dto.response.BindGroupFlowResponse;
import com.pay.open.admin.dto.response.BindGroupResponse;
import com.pay.open.admin.BindMonitorAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/bind")
@RequiredArgsConstructor
public class BindMonitorAdminController {

    private final BindMonitorAdminService bindMonitorAdminService;

    @GetMapping("/group-flow")
    public ApiResponse<PageResult<BindGroupFlowResponse>> pageGroupFlow(BindGroupFlowQuery query) {
        return ApiResponse.ok(bindMonitorAdminService.pageGroupFlow(query));
    }

    @GetMapping("/group-flow/{groupNo}")
    public ApiResponse<BindGroupFlowDetailResponse> groupFlowDetail(@PathVariable String groupNo) {
        return ApiResponse.ok(bindMonitorAdminService.groupFlowDetail(groupNo));
    }

    @GetMapping("/group")
    public ApiResponse<PageResult<BindGroupResponse>> pageGroup(BindGroupQuery query) {
        return ApiResponse.ok(bindMonitorAdminService.pageGroup(query));
    }

    @GetMapping("/group/{groupNo}")
    public ApiResponse<BindGroupResponse> groupDetail(@PathVariable String groupNo) {
        return ApiResponse.ok(bindMonitorAdminService.groupDetail(groupNo));
    }

    @GetMapping("/card")
    public ApiResponse<PageResult<BindCardGroupResponse>> pageGroupedCards(BindGroupQuery query) {
        return ApiResponse.ok(bindMonitorAdminService.pageGroupedCards(query));
    }
}
