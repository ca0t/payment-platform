package com.pay.service.compensation.query;

import com.pay.adapter.ChannelRegistry;
import com.pay.channel.ChannelResult;
import com.pay.channel.RefundRequest;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import com.pay.domain.enums.type.OpType;
import com.pay.mapper.PlatformPayOrderMapper;
import com.pay.mapper.PlatformRefundOrderMapper;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.result.PlatformResultProcessor;
import com.pay.service.result.PlatformResultSideEffectService;
import com.pay.service.support.PlatformBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefundCompensationQueryStrategy extends PlatformBaseService implements CompensationQueryStrategy {

    private final PlatformRefundOrderMapper       refundOrderMapper;
    private final PlatformPayOrderMapper          payOrderMapper;
    private final PlatformResultProcessor         resultProcessor;
    private final PlatformResultSideEffectService sideEffectService;

    @Override
    public OpType opType() {
        return OpType.REFUND;
    }

    @Override
    public ChannelResult query(PlatformCompensationTaskDO task, ChannelRegistry.AdapterWithConfig ac) {
        long logId = platformOpLogService.logBizRequest(
                task.getBizNo(), OpLogType.REFUND_QUERY, OpLogSourceMode.SCHEDULER,
                task.getChannelCode(), task);

        PlatformRefundOrderDO refundOrder = refundOrderMapper.selectByRefundNo(task.getBizNo()).orElse(null);
        PlatformPayOrderDO refundPayOrder = refundOrder == null
                ? null
                : payOrderMapper.selectByPayNo(refundOrder.getPayNo()).orElse(null);

        RefundRequest req = RefundRequest.builder()
                .refundNo(task.getBizNo())
                .payNo(refundOrder == null ? null : refundOrder.getPayNo())
                .channelTraceNo(refundOrder == null ? task.getChannelTraceNo() : refundOrder.getChannelTraceNo())
                .originalAmount(refundPayOrder == null ? null : refundPayOrder.getThisAmount())
                .refundAmount(refundOrder == null ? null : refundOrder.getRefundAmount())
                .channelCode(task.getChannelCode())
                .refundOrderSnapshot(buildRefundOrderSnapshot(refundOrder))
                .payOrderSnapshot(buildPayOrderSnapshot(refundPayOrder, null))
                .refundReason(refundOrder == null ? null : refundOrder.getRefundReason())
                .config(ac.getConfig())
                .logId(logId)
                .build();

        return execute(logId, () -> ac.getAdapter().queryRefund(req));
    }

    @Override
    public PlatformProcessResult settle(String bizNo, ChannelResult result) {
        PlatformProcessResult processResult = resultProcessor.processRefundResult(bizNo, result);
        sideEffectService.apply(processResult, result);
        return processResult;
    }
}
