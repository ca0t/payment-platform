package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.open.admin.dto.PageResult;
import com.pay.admin.dto.request.ChannelSupportBankQuery;
import com.pay.admin.dto.request.ChannelSupportBankRequest;
import com.pay.open.admin.dto.response.ChannelSupportBankResponse;
import com.pay.open.admin.ChannelSupportedBankAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/channel-supported-bank")
@RequiredArgsConstructor
public class ChannelSupportedBankAdminController {

    private final ChannelSupportedBankAdminService channelSupportedBankAdminService;

    @GetMapping
    public ApiResponse<PageResult<ChannelSupportBankResponse>> page(ChannelSupportBankQuery query) {
        return ApiResponse.ok(channelSupportedBankAdminService.pageQuery(query));
    }

    @PostMapping
    public ApiResponse<Void> create(@Valid @RequestBody ChannelSupportBankRequest req) {
        channelSupportedBankAdminService.create(req);
        return ApiResponse.ok();
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody ChannelSupportBankRequest req) {
        channelSupportedBankAdminService.update(id, req);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/enable")
    public ApiResponse<Void> enable(@PathVariable Long id) {
        channelSupportedBankAdminService.enable(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/disable")
    public ApiResponse<Void> disable(@PathVariable Long id) {
        channelSupportedBankAdminService.disable(id);
        return ApiResponse.ok();
    }
}
