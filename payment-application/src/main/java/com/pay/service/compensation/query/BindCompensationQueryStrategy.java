package com.pay.service.compensation.query;

import com.pay.adapter.ChannelRegistry;
import com.pay.channel.BindRequest;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformBindCardDO;
import com.pay.domain.entity.PlatformBindOrderDO;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.status.CardStatus;
import com.pay.domain.enums.type.OpLogType;
import com.pay.domain.enums.type.OpType;
import com.pay.mapper.PlatformBindCardMapper;
import com.pay.mapper.PlatformBindOrderMapper;
import com.pay.service.bind.PlatformBindService;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.result.PlatformResultProcessor;
import com.pay.service.result.PlatformResultSideEffectService;
import com.pay.service.support.PlatformBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BindCompensationQueryStrategy extends PlatformBaseService implements CompensationQueryStrategy {

    private final PlatformBindOrderMapper         bindOrderMapper;
    private final PlatformBindCardMapper          bindCardMapper;
    private final PlatformResultProcessor         resultProcessor;
    private final PlatformResultSideEffectService sideEffectService;
    private final PlatformBindService             bindService;

    @Override
    public OpType opType() {
        return OpType.BIND;
    }

    @Override
    public ChannelResult query(PlatformCompensationTaskDO task, ChannelRegistry.AdapterWithConfig ac) {
        long logId = platformOpLogService.logBizRequest(
                task.getBizNo(), OpLogType.BIND_QUERY, OpLogSourceMode.SCHEDULER,
                task.getChannelCode(), task);

        PlatformBindOrderDO bindOrder = bindOrderMapper.selectByBindOrderNo(task.getBizNo()).orElse(null);
        PlatformBindCardDO  bindCard  = bindOrder == null
                ? null
                : bindCardMapper.selectLatestByBindOrderNoAndStatus(bindOrder.getBindOrderNo(), CardStatus.ACTIVE.name()).orElse(null);

        BindRequest req = BindRequest.builder()
                .bindOrderNo(task.getBizNo())
                .userId(bindOrder == null ? null : bindOrder.getUserId())
                .channelCode(task.getChannelCode())
                .channelTraceNo(bindOrder == null ? task.getChannelTraceNo() : bindOrder.getChannelTraceNo())
                .bindOrderSnapshot(buildBindOrderSnapshot(bindOrder))
                .bindCardSnapshot(buildBindCardSnapshot(bindCard))
                .config(ac.getConfig())
                .logId(logId)
                .build();

        return execute(logId, () -> ac.getAdapter().queryBind(req));
    }

    @Override
    public PlatformProcessResult settle(String bizNo, ChannelResult result) {
        PlatformProcessResult processResult = resultProcessor.processBindResult(bizNo, result);
        sideEffectService.apply(processResult, result);
        // 绑卡终态后需要推进绑卡组（如切换下一通道或标记组成功）
        if (processResult.isStateChanged() && processResult.isAdvanceBindGroup()) {
            bindService.settleGroupAfterExternalResult(bizNo, result);
        }
        return processResult;
    }
}
