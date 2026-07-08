package com.pay.service.compensation.query;

import com.pay.adapter.ChannelRegistry;
import com.pay.channel.ChannelResult;
import com.pay.channel.PayRequest;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import com.pay.domain.enums.type.OpType;
import com.pay.mapper.PlatformPayOrderMapper;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.result.PlatformResultProcessor;
import com.pay.service.result.PlatformResultSideEffectService;
import com.pay.service.support.PlatformBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PayCompensationQueryStrategy extends PlatformBaseService implements CompensationQueryStrategy {

    private final PlatformPayOrderMapper        payOrderMapper;
    private final PlatformResultProcessor       resultProcessor;
    private final PlatformResultSideEffectService sideEffectService;

    @Override
    public OpType opType() {
        return OpType.PAY;
    }

    @Override
    public ChannelResult query(PlatformCompensationTaskDO task, ChannelRegistry.AdapterWithConfig ac) {
        long logId = platformOpLogService.logBizRequest(
                task.getBizNo(), OpLogType.PAY_QUERY, OpLogSourceMode.SCHEDULER,
                task.getChannelCode(), task);

        PlatformPayOrderDO payOrder = payOrderMapper.selectByPayNo(task.getBizNo()).orElse(null);

        PayRequest req = PayRequest.builder()
                .payNo(task.getBizNo())
                .payOrderSnapshot(buildPayOrderSnapshot(payOrder, null))
                .config(ac.getConfig())
                .logId(logId)
                .build();

        return execute(logId, () -> ac.getAdapter().queryPay(req));
    }

    @Override
    public PlatformProcessResult settle(String bizNo, ChannelResult result) {
        PlatformProcessResult processResult = resultProcessor.processPayResult(bizNo, result);
        sideEffectService.apply(processResult, result);
        return processResult;
    }
}
