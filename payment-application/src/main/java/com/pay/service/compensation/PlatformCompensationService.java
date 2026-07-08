package com.pay.service.compensation;

import com.pay.open.command.result.CompensationResultListener;
import com.pay.open.command.result.dto.ApiCompensationResultNotification;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.enums.status.CompensationTaskStatus;
import com.pay.domain.enums.type.OpType;
import com.pay.mapper.PlatformCompensationTaskMapper;
import com.pay.util.PlatformOrderNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 补偿任务服务。
 *
 * <p>职责：
 * <ul>
 *   <li>在处理中结果出现后注册补偿查询任务。</li>
 *   <li>维护补偿任务的重试次数、下次查询时间和终态状态。</li>
 *   <li>在任务完成或耗尽后通知宿主监听器。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformCompensationService {

    private final PlatformCompensationTaskMapper    taskMapper;
    private final PlatformOrderNoGenerator          orderNoGen;
    private final List<CompensationResultListener>  compensationResultListeners;

    @Value("${payment.compensation.retry-intervals:30,60,120,300,600,1800,3600}")
    private String retryIntervalsConfig;

    @Value("${payment.compensation.max-retry:10}")
    private int maxRetry;

    @Value("${payment.compensation.claim-seconds:120}")
    private int claimSeconds;

    /**
     * 注册补偿任务。
     *
     * @param bizNo 业务单号
     * @param channelCode 通道编码
     * @param channelTraceNo 通道流水号
     * @param opType 操作类型
     */
    @Transactional
    public void register(String bizNo, String channelCode, String channelTraceNo, OpType opType) {
        // 幂等检查：已存在 PENDING 状态的任务时跳过，避免重复注册
        if (taskMapper.existsByBizNoAndStatus(bizNo, CompensationTaskStatus.PENDING)) {
            log.info("[platform] [补偿] 业务流水号 {} 已存在补偿任务，跳过", bizNo);
            return;
        }
        PlatformCompensationTaskDO task = new PlatformCompensationTaskDO();
        task.setTaskId(orderNoGen.generateTaskId());
        task.setBizNo(bizNo);
        task.setChannelCode(channelCode);
        task.setChannelTraceNo(channelTraceNo);
        task.setOpType(opType);
        // 按退避算法计算第一次查询时间（retryIndex=0 对应最短间隔）
        task.setNextQueryTime(computeNextTime(0));
        task.setRetryCount(0);
        task.setMaxRetry(maxRetry);
        task.setStatus(CompensationTaskStatus.PENDING);
        taskMapper.insert(task);
        log.info("[platform] [补偿] 补偿任务已注册：taskId={}, bizNo={}", task.getTaskId(), bizNo);
    }

    /**
     * 根据查询结果状态更新补偿任务。
     *
     * @param task 补偿任务
     * @param resultStatus 通道结果状态
     */
    @Transactional
    public void updateAfterQuery(PlatformCompensationTaskDO task, ChannelResult.Status resultStatus) {
        updateAfterQuery(task, ChannelResult.builder().status(resultStatus).build());
    }

    /**
     * 根据完整查询结果更新补偿任务，并在事务提交后通知宿主扩展点。
     *
     * @param task 补偿任务
     * @param result 通道标准结果
     */
    @Transactional
    public void updateAfterQuery(PlatformCompensationTaskDO task, ChannelResult result) {
        // result 为 null 或状态为空时降级为 PROCESSING，保证任务继续重试
        ChannelResult.Status resultStatus = result == null || result.getStatus() == null
                ? ChannelResult.Status.PROCESSING : result.getStatus();
        if (Objects.equals(resultStatus, ChannelResult.Status.SUCCESS)
                || Objects.equals(resultStatus, ChannelResult.Status.FAILED)) {
            // 终态（成功或失败）：补偿任务完成，不再重试
            taskMapper.markDone(task.getTaskId());
            log.info("[platform] [补偿] 补偿任务已完成: taskId={}", task.getTaskId());
            publishAfterCommit(buildNotification(task, result, CompensationTaskStatus.DONE, task.getRetryCount(), null));
        } else {
            // 仍在处理中：检查重试次数是否耗尽
            int nextRetryCount = task.getRetryCount() + 1;
            if (nextRetryCount >= task.getMaxRetry()) {
                // 重试次数耗尽：标记为 EXHAUSTED，通知上层人工介入
                taskMapper.markExhausted(task.getTaskId());
                log.info("[platform] [补偿] 补偿任务在 {} 次重试后已耗尽: taskId={}, bizNo={}",
                        nextRetryCount, task.getTaskId(), task.getBizNo());
                publishAfterCommit(buildNotification(task, result, CompensationTaskStatus.EXHAUSTED, nextRetryCount, null));
            } else {
                // 还有重试机会：按退避算法计算下次查询时间并写回数据库
                LocalDateTime nextQueryTime = computeNextTime(nextRetryCount);
                taskMapper.incrementRetry(task.getTaskId(), nextQueryTime);
                log.debug("[platform] [补偿] 补偿任务重试：taskId={}, 当前重试次数={}", task.getTaskId(), nextRetryCount);
                publishAfterCommit(buildNotification(task, result, CompensationTaskStatus.PENDING, nextRetryCount, nextQueryTime));
            }
        }
    }

    /**
     * 领取补偿任务执行权。
     *
     * @param task 补偿任务
     * @return {@code true} 表示本实例领取成功
     */
    @Transactional
    public boolean claimForQuery(PlatformCompensationTaskDO task) {
        return taskMapper.claimForQuery(task.getTaskId(), LocalDateTime.now(),
                LocalDateTime.now().plusSeconds(claimSeconds)) > 0;
    }

    /**
     * 手动收口业务侧直接关闭的补偿任务。
     *
     * <p>仅用于业务代码直接改终态、未经过副作用执行器的场景，例如支付超时关闭或业务主动关闭。
     *
     * @param bizNo 业务单号
     * @param opType 操作类型
     * @return 被收口的任务数量
     */
    @Transactional
    public int markCompensationDone(String bizNo, OpType opType) {
        if (StringUtils.isBlank(bizNo) || opType == null) {
            return 0;
        }
        int updated = taskMapper.markDoneByBizNoAndOpType(StringUtils.trim(bizNo), opType, CompensationTaskStatus.PENDING);
        if (updated > 0) {
            log.info("[platform] [补偿] 补偿任务已收口为 DONE: bizNo={}, opType={}, count={}",
                    bizNo, opType, updated);
        }
        return updated;
    }

    /**
     * 根据重试序号计算下一次查询时间。
     */
    private LocalDateTime computeNextTime(int retryIndex) {
        int[] intervals = parseIntervals();
        int idx = Math.min(retryIndex, intervals.length - 1);
        return LocalDateTime.now().plusSeconds(intervals[idx]);
    }

    /**
     * 解析补偿重试间隔配置。
     */
    private int[] parseIntervals() {
        String[] parts = retryIntervalsConfig.split(",");
        int[] result = new int[parts.length];
        for (int i = 0; i < parts.length; i++) result[i] = Integer.parseInt(parts[i].trim());
        return result;
    }

    /**
     * 构造补偿结果通知模型。
     */
    private ApiCompensationResultNotification buildNotification(PlatformCompensationTaskDO task,
                                                                ChannelResult result,
                                                                CompensationTaskStatus taskStatus,
                                                                int retryCount,
                                                                LocalDateTime nextQueryTime) {
        ChannelResult safeResult = result == null || result.getStatus() == null
                ? ChannelResult.builder().status(ChannelResult.Status.PROCESSING).build()
                : result;
        return ApiCompensationResultNotification.builder()
                .taskId(task.getTaskId())
                .bizNo(task.getBizNo())
                .opType(task.getOpType() == null ? null : task.getOpType().name())
                .channelCode(task.getChannelCode())
                .channelTraceNo(StringUtils.firstNonBlank(safeResult.getChannelTraceNo(), task.getChannelTraceNo()))
                .retryCount(retryCount)
                .maxRetry(task.getMaxRetry())
                .taskStatus(taskStatus == null ? null : taskStatus.name())
                .resultStatus(safeResult.getStatus())
                .action(safeResult.getAction())
                .failCode(safeResult.getFailCode())
                .failMsg(safeResult.getFailMsg())
                .rawResponse(safeResult.getRawResponse())
                .nextQueryTime(nextQueryTime)
                .notifiedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 在事务提交后发布补偿结果通知。
     */
    private void publishAfterCommit(ApiCompensationResultNotification notification) {
        if (ObjectUtils.isEmpty(compensationResultListeners)) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()
                || !TransactionSynchronizationManager.isActualTransactionActive()) {
            notifyListeners(notification);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notifyListeners(notification);
            }
        });
    }

    /**
     * 顺序通知所有补偿结果监听器。
     */
    private void notifyListeners(ApiCompensationResultNotification notification) {
        for (CompensationResultListener listener : compensationResultListeners) {
            try {
                listener.onCompensationResult(notification);
            } catch (Exception e) {
                log.error("[platform] [补偿] 补偿结果监听器执行失败: listener={}, taskId={}, bizNo={}, error={}",
                        listener.getClass().getName(), notification.getTaskId(), notification.getBizNo(),
                        e.getMessage(), e);
            }
        }
    }
}
