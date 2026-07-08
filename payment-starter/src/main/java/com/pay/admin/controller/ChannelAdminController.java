package com.pay.admin.controller;

import com.pay.open.admin.dto.ApiResponse;
import com.pay.admin.dto.request.ChannelConfigRequest;
import com.pay.open.admin.ChannelAdminService;
import com.pay.open.admin.dto.response.ChannelConfigResponse;
import com.pay.open.admin.dto.response.EnumOptionResponse;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PaySource;
import com.pay.domain.enums.mode.PayoutMode;
import com.pay.domain.enums.mode.RefundMode;
import com.pay.domain.enums.mode.ResultMode;
import com.pay.domain.enums.SignScheme;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
@RequestMapping("${payment.admin.path-prefix:/payment-admin}/api/channel")
@RequiredArgsConstructor
public class ChannelAdminController {

    private final ChannelAdminService channelAdminService;

    @GetMapping
    public ApiResponse<List<ChannelConfigResponse>> list() {
        return ApiResponse.ok(channelAdminService.listAll());
    }

    @GetMapping("/{channelCode}")
    public ApiResponse<ChannelConfigResponse> detail(@PathVariable String channelCode) {
        return ApiResponse.ok(channelAdminService.getDetail(channelCode));
    }

    @PostMapping
    public ApiResponse<Void> create(@Valid @RequestBody ChannelConfigRequest req) {
        channelAdminService.create(req);
        return ApiResponse.ok();
    }

    @PutMapping("/{channelCode}")
    public ApiResponse<Void> update(@PathVariable String channelCode,
                                    @Valid @RequestBody ChannelConfigRequest req) {
        channelAdminService.update(channelCode, req);
        return ApiResponse.ok();
    }

    @PostMapping("/{channelCode}/enable")
    public ApiResponse<Void> enable(@PathVariable String channelCode) {
        channelAdminService.enable(channelCode);
        return ApiResponse.ok();
    }

    @PostMapping("/{channelCode}/disable")
    public ApiResponse<Void> disable(@PathVariable String channelCode) {
        channelAdminService.disable(channelCode);
        return ApiResponse.ok();
    }

    @PostMapping("/{channelCode}/reload")
    public ApiResponse<Void> reload(@PathVariable String channelCode) {
        channelAdminService.reload(channelCode);
        return ApiResponse.ok();
    }

    @PostMapping("/{channelCode}/test")
    public ApiResponse<String> test(@PathVariable String channelCode) {
        return ApiResponse.ok(channelAdminService.testConnection(channelCode));
    }

    @GetMapping("/signMode")
    public ApiResponse<List<EnumOptionResponse>> signMode() {
        return ApiResponse.ok(Arrays.stream(SignScheme.values())
                .map(item -> new EnumOptionResponse(item.name(), item.getDesc()))
                .collect(Collectors.toList()));
    }

    @GetMapping("/payMode")
    public ApiResponse<List<EnumOptionResponse>> payMode() {
        return ApiResponse.ok(Arrays.stream(PayMode.values())
                .map(item -> new EnumOptionResponse(item.name(), item.getDesc()))
                .collect(Collectors.toList()));
    }

    @GetMapping("/paySource")
    public ApiResponse<List<EnumOptionResponse>> paySource() {
        return ApiResponse.ok(Arrays.stream(PaySource.values())
                .map(item -> new EnumOptionResponse(item.name(), item.getDesc()))
                .collect(Collectors.toList()));
    }

    @GetMapping("/bindMode")
    public ApiResponse<List<EnumOptionResponse>> bindMode() {
        return ApiResponse.ok(Arrays.stream(BindMode.values())
                .map(item -> new EnumOptionResponse(item.name(), item.getDesc()))
                .collect(Collectors.toList()));
    }

    @GetMapping("/resultMode")
    public ApiResponse<List<EnumOptionResponse>> resultMode() {
        return ApiResponse.ok(Arrays.stream(ResultMode.values())
                .map(item -> new EnumOptionResponse(item.name(), item.getDesc()))
                .collect(Collectors.toList()));
    }

    @GetMapping("/payoutMode")
    public ApiResponse<List<EnumOptionResponse>> payoutMode() {
        return ApiResponse.ok(Arrays.stream(PayoutMode.values())
                .map(item -> new EnumOptionResponse(item.name(), item.getDesc()))
                .collect(Collectors.toList()));
    }

    @GetMapping("/refundMode")
    public ApiResponse<List<EnumOptionResponse>> refundMode() {
        return ApiResponse.ok(Arrays.stream(RefundMode.values())
                .map(item -> new EnumOptionResponse(item.name(), item.getDesc()))
                .collect(Collectors.toList()));
    }
}
