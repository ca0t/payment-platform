package com.pay.service.compensation.query;

import com.pay.adapter.ChannelRegistry;
import com.pay.channel.ChannelResult;
import com.pay.channel.PayoutRequest;
import com.pay.domain.entity.PlatformBindCardDO;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.entity.PlatformPayoutOrderDO;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import com.pay.domain.enums.type.OpType;
import com.pay.idempotent.IdempotentKeyGenerator;
import com.pay.idempotent.PlatformIdempotentService;
import com.pay.mapper.PlatformBindCardMapper;
import com.pay.mapper.PlatformPayoutOrderMapper;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.result.PlatformResultProcessor;
import com.pay.service.result.PlatformResultSideEffectService;
import com.pay.service.support.PlatformBaseService;
import com.pay.util.RequestIpUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
@RequiredArgsConstructor
public class PayoutCompensationQueryStrategy extends PlatformBaseService implements CompensationQueryStrategy {

    private final PlatformPayoutOrderMapper       payoutOrderMapper;
    private final PlatformBindCardMapper          bindCardMapper;
    private final PlatformResultProcessor         resultProcessor;
    private final PlatformResultSideEffectService sideEffectService;
    private final PlatformIdempotentService       idempotentService;

    @Override
    public OpType opType() {
        return OpType.PAYOUT;
    }

    @Override
    public ChannelResult query(PlatformCompensationTaskDO task, ChannelRegistry.AdapterWithConfig ac) {
        long logId = platformOpLogService.logBizRequest(
                task.getBizNo(), OpLogType.PAYOUT_QUERY, OpLogSourceMode.SCHEDULER,
                task.getChannelCode(), task);

        PlatformPayoutOrderDO payoutOrder = payoutOrderMapper.selectByPayoutNo(task.getBizNo()).orElse(null);
        PlatformBindCardDO payoutCard = (Objects.isNull(payoutOrder) || Objects.isNull(payoutOrder.getBankCardId()))
                ? null
                : bindCardMapper.selectById(payoutOrder.getBankCardId());

        PayoutRequest req = PayoutRequest.builder()
                .payoutNo(task.getBizNo())
                .bizOrderNo(payoutOrder == null ? null : payoutOrder.getBizOrderNo())
                .userId(payoutOrder == null ? null : payoutOrder.getUserId())
                .amount(payoutOrder == null ? null : payoutOrder.getAmount())
                .channelCode(task.getChannelCode())
                .payoutOrderSnapshot(buildPayoutOrderSnapshot(payoutOrder))
                .bindCardSnapshot(buildBindCardSnapshot(payoutCard))
                .channelTraceNo(payoutOrder == null ? task.getChannelTraceNo() : payoutOrder.getChannelTraceNo())
                .config(ac.getConfig())
                .clientIp(RequestIpUtil.resolveClientIp(null))   // 部分通道查询也需要 IP
                .logId(logId)
                .build();

        return execute(logId, () -> ac.getAdapter().queryPayout(req));
    }

    @Override
    public PlatformProcessResult settle(String bizNo, ChannelResult result) {
        PlatformProcessResult processResult = resultProcessor.processPayoutResult(bizNo, result);
        sideEffectService.apply(processResult, result);
        return processResult;
    }
}
