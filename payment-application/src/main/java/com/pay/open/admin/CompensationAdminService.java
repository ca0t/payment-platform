package com.pay.open.admin;

import com.pay.adapter.ChannelRegistry;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.enums.type.OpType;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.PageResult;
import com.pay.admin.dto.request.CompensationQuery;
import com.pay.open.admin.convert.AdminQueryMapper;
import com.pay.open.admin.dto.response.CompensationTaskResponse;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.pay.service.PlatformCompensationTaskService;
import com.pay.service.compensation.PlatformCompensationService;
import com.pay.service.compensation.query.CompensationQueryStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 补偿任务后台管理服务。
 *
 * <p>手动重试逻辑通过 {@link CompensationQueryStrategy} 路由，
 * 与调度器共用同一套 query + settle 实现，消除分叉。</p>
 */
@Slf4j
@Service
public class CompensationAdminService {

    private final PlatformCompensationTaskService         platformCompensationTaskService;
    private final ChannelRegistry                         channelRegistry;
    private final PlatformCompensationService             platformCompensationService;
    private final AdminQueryMapper                        adminQueryMapper;
    private final Map<OpType, CompensationQueryStrategy>  strategyMap;

    public CompensationAdminService(
            PlatformCompensationTaskService platformCompensationTaskService,
            ChannelRegistry channelRegistry,
            PlatformCompensationService platformCompensationService,
            AdminQueryMapper adminQueryMapper,
            List<CompensationQueryStrategy> strategies) {
        this.platformCompensationTaskService = platformCompensationTaskService;
        this.channelRegistry                 = channelRegistry;
        this.platformCompensationService     = platformCompensationService;
        this.adminQueryMapper                = adminQueryMapper;
        this.strategyMap = strategies.stream()
                .collect(Collectors.toMap(CompensationQueryStrategy::opType, Function.identity()));
    }

    public PageResult<CompensationTaskResponse> pageQuery(CompensationQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        List<PlatformCompensationTaskDO> list =
                platformCompensationTaskService.selectByQuery(adminQueryMapper.toCompensationQueryCondition(query));
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(),
                adminQueryMapper.toCompensationTaskResponseList(list));
    }

    /**
     * 后台手动触发单个补偿任务重试。
     *
     * <p>与调度器路径的区别：Admin 手动重试直接调用 settle() 同步推进状态机，
     * 不经过 ResultInbox，操作结果可即时返回给后台用户。</p>
     */
    public String retryTask(String taskId) {
        PlatformCompensationTaskDO task = platformCompensationTaskService.selectByTaskId(taskId)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "任务不存在: " + taskId));

        try {
            CompensationQueryStrategy strategy = resolveStrategy(task.getOpType());
            ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(task.getChannelCode());

            ChannelResult result = strategy.query(task, ac);
            strategy.settle(task.getBizNo(), result);
            platformCompensationService.updateAfterQuery(task, result);

            log.info("[CompensationAdmin] 手动重试完成 taskId={} result={}", taskId, result.getStatus());
            return "执行完成，结果: " + result.getStatus();

        } catch (Exception e) {
            log.error("[CompensationAdmin] 手动重试失败 taskId={}", taskId, e);
            return "执行失败: " + e.getMessage();
        }
    }

    public int resetExhausted() {
        return platformCompensationTaskService.resetExhaustedToPending();
    }

    private CompensationQueryStrategy resolveStrategy(OpType opType) {
        CompensationQueryStrategy strategy = strategyMap.get(opType);
        if (strategy == null) {
            throw new PaymentException("UNSUPPORTED_OP_TYPE", "不支持的操作类型: " + opType);
        }
        return strategy;
    }
}
