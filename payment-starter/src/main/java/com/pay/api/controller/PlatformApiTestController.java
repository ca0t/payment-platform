package com.pay.api.controller;

import com.pay.open.api.PBillPaymentSessionApi;
import com.pay.open.api.PBillRouteConfigApi;
import com.pay.open.api.PBindCardApi;
import com.pay.open.api.PBindGroupApi;
import com.pay.open.api.PBindOrderApi;
import com.pay.open.api.PBindRouteConfigApi;
import com.pay.open.api.PChannelAdapterApi;
import com.pay.open.api.PChannelConfigApi;
import com.pay.open.api.PChannelSupportedBankApi;
import com.pay.open.api.PCompensationTaskApi;
import com.pay.open.api.PDeductRuleConfigApi;
import com.pay.open.api.PIdempotentRecordApi;
import com.pay.open.api.POpLogApi;
import com.pay.open.api.PPayOrderApi;
import com.pay.open.api.PPayoutConfigApi;
import com.pay.open.api.PPayoutOrderApi;
import com.pay.open.api.PPluginScanHistoryApi;
import com.pay.open.api.PRefundOrderApi;
import com.pay.open.api.PResultInboxDbApi;
import com.pay.open.api.dto.request.PBillPaymentSessionApiQueryCondition;
import com.pay.open.api.dto.request.PBillRouteConfigApiQueryCondition;
import com.pay.open.api.dto.request.PBindCardApiQueryCondition;
import com.pay.open.api.dto.request.PBindGroupApiQueryCondition;
import com.pay.open.api.dto.request.PBindOrderApiQueryCondition;
import com.pay.open.api.dto.request.PBindRouteConfigApiQueryCondition;
import com.pay.open.api.dto.request.PChannelAdapterApiQueryCondition;
import com.pay.open.api.dto.request.PChannelConfigApiQueryCondition;
import com.pay.open.api.dto.request.PChannelSupportedBankApiQueryCondition;
import com.pay.open.api.dto.request.PCompensationTaskApiQueryCondition;
import com.pay.open.api.dto.request.PDeductRuleConfigApiQueryCondition;
import com.pay.open.api.dto.request.PIdempotentRecordApiQueryCondition;
import com.pay.open.api.dto.request.POpLogApiQueryCondition;
import com.pay.open.api.dto.request.PPayOrderApiQueryCondition;
import com.pay.open.api.dto.request.PPayoutConfigApiQueryCondition;
import com.pay.open.api.dto.request.PPayoutOrderApiQueryCondition;
import com.pay.open.api.dto.request.PPluginScanHistoryApiQueryCondition;
import com.pay.open.api.dto.request.PRefundOrderApiQueryCondition;
import com.pay.open.api.dto.request.PResultInboxDbApiQueryCondition;
import com.pay.open.api.dto.response.PBillPaymentSessionApiResponse;
import com.pay.open.api.dto.response.PBillRouteConfigApiResponse;
import com.pay.open.api.dto.response.PBindCardApiResponse;
import com.pay.open.api.dto.response.PBindGroupApiResponse;
import com.pay.open.api.dto.response.PBindOrderApiResponse;
import com.pay.open.api.dto.response.PBindRouteConfigApiResponse;
import com.pay.open.api.dto.response.PChannelAdapterApiResponse;
import com.pay.open.api.dto.response.PChannelConfigApiResponse;
import com.pay.open.api.dto.response.PChannelSupportedBankApiResponse;
import com.pay.open.api.dto.response.PCompensationTaskApiResponse;
import com.pay.open.api.dto.response.PDeductRuleConfigApiResponse;
import com.pay.open.api.dto.response.PIdempotentRecordApiResponse;
import com.pay.open.api.dto.response.POpLogApiResponse;
import com.pay.open.api.dto.response.PPayOrderApiResponse;
import com.pay.open.api.dto.response.PPayoutConfigApiResponse;
import com.pay.open.api.dto.response.PPayoutOrderApiResponse;
import com.pay.open.api.dto.response.PPluginScanHistoryApiResponse;
import com.pay.open.api.dto.response.PRefundOrderApiResponse;
import com.pay.open.api.dto.response.PResultInboxDbApiResponse;
import com.pay.domain.enums.status.CardStatus;
import com.pay.domain.enums.type.ChannelAdapterSourceType;
import com.pay.channel.ChannelResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/payment-test-api")
@RequiredArgsConstructor
public class PlatformApiTestController {

    // ==================== 通道配置 ====================
    private final PChannelConfigApi pChannelConfigApi;

    @GetMapping("/channel-config/all")
    public List<PChannelConfigApiResponse> channelConfigAll() {
        return pChannelConfigApi.all();
    }

    @GetMapping("/channel-config/by-code/{channelCode}")
    public PChannelConfigApiResponse channelConfigByCode(@PathVariable String channelCode) {
        return pChannelConfigApi.getByChannelCode(channelCode);
    }

    @GetMapping("/channel-config/by-adapter-type")
    public List<PChannelConfigApiResponse> channelConfigByAdapterType(@RequestParam String adapterType) {
        return pChannelConfigApi.getByAdapterType(adapterType);
    }

    @PostMapping("/channel-config/condition")
    public List<PChannelConfigApiResponse> channelConfigCondition(@RequestBody(required = false) PChannelConfigApiQueryCondition query) {
        return pChannelConfigApi.condition(query);
    }

    // ==================== 支付单 ====================
    private final PPayOrderApi pPayOrderApi;

    @GetMapping("/pay-order/by-pay-no/{payNo}")
    public PPayOrderApiResponse payOrderByPayNo(@PathVariable String payNo) {
        return pPayOrderApi.getByPayNo(payNo);
    }

    @GetMapping("/pay-order/by-channel-trace-no/{channelTraceNo}")
    public PPayOrderApiResponse payOrderByChannelTraceNo(@PathVariable String channelTraceNo) {
        return pPayOrderApi.getByChannelTraceNo(channelTraceNo);
    }

    @GetMapping("/pay-order/by-biz-bill-no")
    public List<PPayOrderApiResponse> payOrderByBizBillNo(@RequestParam String bizBillNo) {
        return pPayOrderApi.getByBizBillNo(bizBillNo);
    }

    @PostMapping("/pay-order/condition")
    public List<PPayOrderApiResponse> payOrderCondition(@RequestBody(required = false) PPayOrderApiQueryCondition query) {
        return pPayOrderApi.condition(query);
    }

    // ==================== 退款单 ====================
    private final PRefundOrderApi pRefundOrderApi;

    @GetMapping("/refund-order/by-refund-no/{refundNo}")
    public PRefundOrderApiResponse refundOrderByRefundNo(@PathVariable String refundNo) {
        return pRefundOrderApi.getByRefundNo(refundNo);
    }

    @GetMapping("/refund-order/by-channel-trace-no/{channelTraceNo}")
    public PRefundOrderApiResponse refundOrderByChannelTraceNo(@PathVariable String channelTraceNo) {
        return pRefundOrderApi.getByChannelTraceNo(channelTraceNo);
    }

    @GetMapping("/refund-order/by-pay-no")
    public List<PRefundOrderApiResponse> refundOrderByPayNo(@RequestParam String payNo) {
        return pRefundOrderApi.getByPayNo(payNo);
    }

    @PostMapping("/refund-order/condition")
    public List<PRefundOrderApiResponse> refundOrderCondition(@RequestBody(required = false) PRefundOrderApiQueryCondition query) {
        return pRefundOrderApi.condition(query);
    }

    // ==================== 代付单 ====================
    private final PPayoutOrderApi pPayoutOrderApi;

    @GetMapping("/payout-order/by-payout-no/{payoutNo}")
    public PPayoutOrderApiResponse payoutOrderByPayoutNo(@PathVariable String payoutNo) {
        return pPayoutOrderApi.getByPayoutNo(payoutNo);
    }

    @GetMapping("/payout-order/by-biz-order-no/{bizOrderNo}")
    public PPayoutOrderApiResponse payoutOrderByBizOrderNo(@PathVariable String bizOrderNo) {
        return pPayoutOrderApi.getByBizOrderNo(bizOrderNo);
    }

    @GetMapping("/payout-order/by-channel-trace-no/{channelTraceNo}")
    public PPayoutOrderApiResponse payoutOrderByChannelTraceNo(@PathVariable String channelTraceNo) {
        return pPayoutOrderApi.getByChannelTraceNo(channelTraceNo);
    }

    @PostMapping("/payout-order/condition")
    public List<PPayoutOrderApiResponse> payoutOrderCondition(@RequestBody(required = false) PPayoutOrderApiQueryCondition query) {
        return pPayoutOrderApi.condition(query);
    }

    // ==================== 代付配置 ====================
    private final PPayoutConfigApi pPayoutConfigApi;

    @GetMapping("/payout-config/all")
    public List<PPayoutConfigApiResponse> payoutConfigAll() {
        return pPayoutConfigApi.all();
    }

    @GetMapping("/payout-config/by-key/{configKey}")
    public PPayoutConfigApiResponse payoutConfigByKey(@PathVariable String configKey) {
        return pPayoutConfigApi.getByKey(configKey);
    }

    @GetMapping("/payout-config/payout-channel")
    public PPayoutConfigApiResponse payoutConfigPayoutChannel() {
        return pPayoutConfigApi.getPayoutChannel();
    }

    @PostMapping("/payout-config/condition")
    public List<PPayoutConfigApiResponse> payoutConfigCondition(@RequestBody(required = false) PPayoutConfigApiQueryCondition query) {
        return pPayoutConfigApi.condition(query);
    }

    // ==================== 绑卡 ====================
    private final PBindCardApi pBindCardApi;

    @GetMapping("/bind-card/{id}")
    public PBindCardApiResponse bindCardById(@PathVariable Long id) {
        return pBindCardApi.getById(id);
    }

    @GetMapping("/bind-card/by-user/{userId}")
    public List<PBindCardApiResponse> bindCardByUserId(@PathVariable Long userId) {
        return pBindCardApi.getByUserId(userId);
    }

    @GetMapping("/bind-card/by-user-and-status")
    public List<PBindCardApiResponse> bindCardByUserIdAndStatus(@RequestParam Long userId,
                                                                @RequestParam CardStatus status) {
        return pBindCardApi.getByUserIdAndStatus(userId, status);
    }

    @GetMapping("/bind-card/by-user-and-channel")
    public List<PBindCardApiResponse> bindCardByUserIdAndChannel(@RequestParam Long userId,
                                                                 @RequestParam(required = false) String channelCode) {
        return pBindCardApi.getByUserIdAndChanneCode(userId, channelCode);
    }

    @PostMapping("/bind-card/condition")
    public List<PBindCardApiResponse> bindCardCondition(@RequestBody(required = false) PBindCardApiQueryCondition query) {
        return pBindCardApi.condition(query);
    }

    // ==================== 绑卡单 ====================
    private final PBindOrderApi pBindOrderApi;

    @GetMapping("/bind-order/by-bind-order-no/{bindOrderNo}")
    public PBindOrderApiResponse bindOrderByBindOrderNo(@PathVariable String bindOrderNo) {
        return pBindOrderApi.getByBindOrderNo(bindOrderNo);
    }

    @GetMapping("/bind-order/by-channel-trace-no/{channelTraceNo}")
    public PBindOrderApiResponse bindOrderByChannelTraceNo(@PathVariable String channelTraceNo) {
        return pBindOrderApi.getByChannelTraceNo(channelTraceNo);
    }

    @GetMapping("/bind-order/by-group-no")
    public List<PBindOrderApiResponse> bindOrderByGroupNo(@RequestParam String groupNo) {
        return pBindOrderApi.getByGroupNo(groupNo);
    }

    @PostMapping("/bind-order/condition")
    public List<PBindOrderApiResponse> bindOrderCondition(@RequestBody(required = false) PBindOrderApiQueryCondition query) {
        return pBindOrderApi.condition(query);
    }

    // ==================== 绑卡组 ====================
    private final PBindGroupApi pBindGroupApi;

    @GetMapping("/bind-group/{groupNo}")
    public PBindGroupApiResponse bindGroupByGroupNo(@PathVariable String groupNo) {
        return pBindGroupApi.getByGroupNo(groupNo);
    }

    @GetMapping("/bind-group/by-user/{userId}")
    public List<PBindGroupApiResponse> bindGroupByUserId(@PathVariable Long userId) {
        return pBindGroupApi.getByUserId(userId);
    }

    @GetMapping("/bind-group/by-user-and-status")
    public List<PBindGroupApiResponse> bindGroupByUserIdAndStatus(@RequestParam Long userId,
                                                                  @RequestParam ChannelResult.Status status) {
        return pBindGroupApi.getByUserIdAndStatus(userId, status);
    }

    @GetMapping("/bind-group/by-user-and-channel")
    public List<PBindGroupApiResponse> bindGroupByUserIdAndChannel(@RequestParam Long userId,
                                                                   @RequestParam(required = false) String channelCode) {
        return pBindGroupApi.getByUserIdAndChanneCode(userId, channelCode);
    }

    @PostMapping("/bind-group/condition")
    public List<PBindGroupApiResponse> bindGroupCondition(@RequestBody(required = false) PBindGroupApiQueryCondition query) {
        return pBindGroupApi.condition(query);
    }

    // ==================== 账单路由配置 ====================
    private final PBillRouteConfigApi pBillRouteConfigApi;

    @GetMapping("/bill-route/all")
    public List<PBillRouteConfigApiResponse> billRouteAll() {
        return pBillRouteConfigApi.all();
    }

    @GetMapping("/bill-route/by-bill-type")
    public List<PBillRouteConfigApiResponse> billRouteByBillType(@RequestParam String type) {
        return pBillRouteConfigApi.getByBillType(type);
    }

    @PostMapping("/bill-route/condition")
    public List<PBillRouteConfigApiResponse> billRouteCondition(@RequestBody(required = false) PBillRouteConfigApiQueryCondition query) {
        return pBillRouteConfigApi.condition(query);
    }

    // ==================== 账单支付会话 ====================
    private final PBillPaymentSessionApi pBillPaymentSessionApi;

    @GetMapping("/bill-session/by-biz-bill-no")
    public Optional<PBillPaymentSessionApiResponse> billSessionByBizBillNo(@RequestParam String bizBillNo) {
        return pBillPaymentSessionApi.getByBizBillNo(bizBillNo);
    }

    @PostMapping("/bill-session/condition")
    public List<PBillPaymentSessionApiResponse> billSessionCondition(@RequestBody(required = false) PBillPaymentSessionApiQueryCondition query) {
        return pBillPaymentSessionApi.condition(query);
    }

    // ==================== 绑卡路由配置 ====================
    private final PBindRouteConfigApi pBindRouteConfigApi;

    @GetMapping("/bind-route/all")
    public List<PBindRouteConfigApiResponse> bindRouteAll() {
        return pBindRouteConfigApi.all();
    }

    @GetMapping("/bind-route/by-channel-code/{channelCode}")
    public PBindRouteConfigApiResponse bindRouteByChannelCode(@PathVariable String channelCode) {
        return pBindRouteConfigApi.getByChannelCode(channelCode);
    }

    @PostMapping("/bind-route/condition")
    public List<PBindRouteConfigApiResponse> bindRouteCondition(@RequestBody(required = false) PBindRouteConfigApiQueryCondition query) {
        return pBindRouteConfigApi.condition(query);
    }

    // ==================== 通道适配器 ====================
    private final PChannelAdapterApi pChannelAdapterApi;

    @GetMapping("/adapter/all")
    public List<PChannelAdapterApiResponse> adapterAll() {
        return pChannelAdapterApi.all();
    }

    @GetMapping("/adapter/by-type/{adapterType}")
    public PChannelAdapterApiResponse adapterByType(@PathVariable String adapterType) {
        return pChannelAdapterApi.getByAdapterType(adapterType);
    }

    @GetMapping("/adapter/by-source-type")
    public List<PChannelAdapterApiResponse> adapterBySourceType(@RequestParam ChannelAdapterSourceType sourceType) {
        return pChannelAdapterApi.getBySourceType(sourceType);
    }

    @PostMapping("/adapter/condition")
    public List<PChannelAdapterApiResponse> adapterCondition(@RequestBody(required = false) PChannelAdapterApiQueryCondition query) {
        return pChannelAdapterApi.condition(query);
    }

    // ==================== 通道支持银行 ====================
    private final PChannelSupportedBankApi pChannelSupportedBankApi;

    @GetMapping("/supported-bank/{channelCode}")
    public List<PChannelSupportedBankApiResponse> supportedBankByChannelCode(@PathVariable String channelCode) {
        return pChannelSupportedBankApi.getByChannelCode(channelCode);
    }

    @GetMapping("/supported-bank/by-code-and-bank")
    public PChannelSupportedBankApiResponse supportedBankByChannelCodeAndBankCode(
            @RequestParam String channelCode, @RequestParam String bankCode) {
        return pChannelSupportedBankApi.getByChannelCodeAndBankCode(channelCode, bankCode);
    }

    @PostMapping("/supported-bank/condition")
    public List<PChannelSupportedBankApiResponse> supportedBankCondition(
            @RequestBody(required = false) PChannelSupportedBankApiQueryCondition query) {
        return pChannelSupportedBankApi.condition(query);
    }

    // ==================== 扣款规则配置 ====================
    private final PDeductRuleConfigApi pDeductRuleConfigApi;

    @GetMapping("/deduct-rule/all")
    public List<PDeductRuleConfigApiResponse> deductRuleAll() {
        return pDeductRuleConfigApi.all();
    }

    @GetMapping("/deduct-rule/by-channel-code/{channelCode}")
    public PDeductRuleConfigApiResponse deductRuleByChannelCode(@PathVariable String channelCode) {
        return pDeductRuleConfigApi.getByChannelCode(channelCode);
    }

    @PostMapping("/deduct-rule/condition")
    public List<PDeductRuleConfigApiResponse> deductRuleCondition(@RequestBody(required = false) PDeductRuleConfigApiQueryCondition query) {
        return pDeductRuleConfigApi.condition(query);
    }

    // ==================== 补偿任务 ====================
    private final PCompensationTaskApi pCompensationTaskApi;

    @GetMapping("/compensation/by-task-id/{taskId}")
    public PCompensationTaskApiResponse compensationByTaskId(@PathVariable String taskId) {
        return pCompensationTaskApi.getByTaskId(taskId);
    }

    @GetMapping("/compensation/by-biz-no")
    public List<PCompensationTaskApiResponse> compensationByBizNo(@RequestParam String bizNo) {
        return pCompensationTaskApi.getByBizNo(bizNo);
    }

    @PostMapping("/compensation/condition")
    public List<PCompensationTaskApiResponse> compensationCondition(@RequestBody(required = false) PCompensationTaskApiQueryCondition query) {
        return pCompensationTaskApi.condition(query);
    }

    // ==================== 幂等记录 ====================
    private final PIdempotentRecordApi pIdempotentRecordApi;

    @GetMapping("/idempotent/by-key/{idempotentKey}")
    public PIdempotentRecordApiResponse idempotentByKey(@PathVariable String idempotentKey) {
        return pIdempotentRecordApi.getByIdempotentKey(idempotentKey);
    }

    @GetMapping("/idempotent/by-biz-no")
    public List<PIdempotentRecordApiResponse> idempotentByBizNo(@RequestParam String bizNo) {
        return pIdempotentRecordApi.getByBizNo(bizNo);
    }

    @PostMapping("/idempotent/condition")
    public List<PIdempotentRecordApiResponse> idempotentCondition(@RequestBody(required = false) PIdempotentRecordApiQueryCondition query) {
        return pIdempotentRecordApi.condition(query);
    }

    // ==================== 操作日志 ====================
    private final POpLogApi pOpLogApi;

    @GetMapping("/oplog/{id}")
    public POpLogApiResponse oplogById(@PathVariable Long id) {
        return pOpLogApi.getById(id);
    }

    @GetMapping("/oplog/by-biz-no")
    public List<POpLogApiResponse> oplogByBizNo(@RequestParam String bizNo) {
        return pOpLogApi.getByBizNo(bizNo);
    }

    @GetMapping("/oplog/by-trace-id")
    public List<POpLogApiResponse> oplogByTraceId(@RequestParam String traceId) {
        return pOpLogApi.getByTraceId(traceId);
    }

    @PostMapping("/oplog/condition")
    public List<POpLogApiResponse> oplogCondition(@RequestBody(required = false) POpLogApiQueryCondition query) {
        return pOpLogApi.condition(query);
    }

    // ==================== 插件扫描历史 ====================
    private final PPluginScanHistoryApi pPluginScanHistoryApi;

    @GetMapping("/plugin-history/{id}")
    public PPluginScanHistoryApiResponse pluginHistoryById(@PathVariable Long id) {
        return pPluginScanHistoryApi.getById(id);
    }

    @PostMapping("/plugin-history/condition")
    public List<PPluginScanHistoryApiResponse> pluginHistoryCondition(
            @RequestBody(required = false) PPluginScanHistoryApiQueryCondition query) {
        return pPluginScanHistoryApi.condition(query);
    }

    // ==================== 结果入箱 ====================
    private final PResultInboxDbApi pResultInboxDbApi;

    @GetMapping("/result-inbox/by-event-id/{eventId}")
    public PResultInboxDbApiResponse resultInboxByEventId(@PathVariable String eventId) {
        return pResultInboxDbApi.getByEventId(eventId);
    }

    @GetMapping("/result-inbox/by-biz-no")
    public List<PResultInboxDbApiResponse> resultInboxByBizNo(@RequestParam String bizNo) {
        return pResultInboxDbApi.getByBizNo(bizNo);
    }

    @PostMapping("/result-inbox/condition")
    public List<PResultInboxDbApiResponse> resultInboxCondition(
            @RequestBody(required = false) PResultInboxDbApiQueryCondition query) {
        return pResultInboxDbApi.condition(query);
    }
}
