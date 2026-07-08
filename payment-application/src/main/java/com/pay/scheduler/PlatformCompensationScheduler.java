package com.pay.scheduler;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.pay.adapter.ChannelRegistry;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.enums.type.OpType;
import com.pay.mapper.PlatformCompensationTaskMapper;
import com.pay.service.compensation.PlatformCompensationService;
import com.pay.service.compensation.query.CompensationQueryStrategy;
import com.pay.service.inbox.PlatformResultInboxService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 补偿调度器。
 *
 * <p>职责：
 * <ul>
 *   <li>定时扫描到期的补偿任务。</li>
 *   <li>按 {@link OpType} 路由到对应查询策略。</li>
 *   <li>将查询结果重新写入结果入箱，由统一消费链路收口。</li>
 * </ul>
 */
@Slf4j
@Component
public class PlatformCompensationScheduler {

	private final PlatformCompensationTaskMapper  taskMapper;
	private final ChannelRegistry                 channelRegistry;
	private final PlatformCompensationService     platformCompensationService;
	private final PlatformResultInboxService      platformResultInboxService;
	private final Map<OpType, CompensationQueryStrategy> strategyMap;

	@Value("${payment.compensation.poll-size:100}")
	private int pollSize;

	@Value("${payment.compensation.enabled:true}")
	private boolean enabled;

	/** 独立线程池，隔离补偿任务与主调度线程。 */
	private final ExecutorService executor = new ThreadPoolExecutor(
			2, 2,
			60L, TimeUnit.SECONDS,
			new ArrayBlockingQueue<>(100),
			new ThreadFactoryBuilder().setNameFormat("compensate-task-%d").build(),
			new ThreadPoolExecutor.CallerRunsPolicy()
	);

	/**
	 * 构造补偿调度器，并建立 {@code OpType -> Strategy} 路由表。
	 */
	public PlatformCompensationScheduler(
			PlatformCompensationTaskMapper taskMapper,
			ChannelRegistry channelRegistry,
			PlatformCompensationService platformCompensationService,
			PlatformResultInboxService platformResultInboxService,
			List<CompensationQueryStrategy> strategies) {
		this.taskMapper                  = taskMapper;
		this.channelRegistry             = channelRegistry;
		this.platformCompensationService = platformCompensationService;
		this.platformResultInboxService  = platformResultInboxService;
		this.strategyMap = strategies.stream()
				.collect(Collectors.toMap(CompensationQueryStrategy::opType, Function.identity()));
	}

	/**
	 * 定时扫描并提交补偿任务。
	 */
	@Scheduled(fixedDelay = 30_000)
	public void compensate() {
		if (!enabled) {
			return;
		}

		// 扫描当前时间点到期的待补偿任务
		List<PlatformCompensationTaskDO> dueTasks = taskMapper.selectDueTasks(LocalDateTime.now());

		if (dueTasks.isEmpty()) {
			return;
		}

		log.info("[platform] [补偿调度] 发现 {} 个到期任务，开始处理...", dueTasks.size());

		// 限制单批次数量，防止一次性撑爆线程
		List<PlatformCompensationTaskDO> batch = dueTasks.size() > pollSize
				? dueTasks.subList(0, pollSize) : dueTasks;

		// 异步提交每个任务到独立线程池处理
		batch.forEach(task -> executor.submit(() -> {
			if (platformCompensationService.claimForQuery(task)) {
				processSingle(task);
			}
		}));
	}

	/**
	 * 执行单个补偿任务查询。
	 */
	private void processSingle(PlatformCompensationTaskDO task) {
		try {
			log.debug("[platform] [补偿调度] 处理任务：taskId={}, opType={}, retryCount={}",
					task.getTaskId(), task.getOpType(), task.getRetryCount());

			CompensationQueryStrategy strategy = resolveStrategy(task.getOpType());
			ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(task.getChannelCode());

			ChannelResult result = strategy.query(task, ac);
			// 调度器路径：结果入箱后由 ResultInboxConsumer 统一推进状态机
			// settle() 不在此处调用，保持与原有架构一致（inbox → consumer → processor）
			platformResultInboxService.enqueueCompensationResult(task, result);

			if (result.isFinalState()) {
				log.info("[platform] [补偿调度] 任务完成：taskId={}, bizNo={}, finalStatus={}",
						task.getTaskId(), task.getBizNo(), result.getStatus());
			}

		} catch (Exception e) {
			log.error("[platform] [补偿调度] 任务执行失败：taskId={}, errorMsg={}",
					task.getTaskId(), e.getMessage(), e);
			// 即使异常也推进 retryCount，防止任务永久卡死在 PENDING
			ChannelResult errorResult = ChannelResult.builder()
					.status(ChannelResult.Status.PROCESSING)
					.action(ChannelResult.Action.POLL)
					.channelCode(task.getChannelCode())
					.channelTraceNo(task.getChannelTraceNo())
					.failMsg("[SCHEDULER_ERROR] " + e.getMessage())   // 明确标注异常来源
					.build();
			platformCompensationService.updateAfterQuery(task, errorResult);
		}
	}

	/**
	 * 按操作类型解析补偿查询策略。
	 */
	private CompensationQueryStrategy resolveStrategy(OpType opType) {
		CompensationQueryStrategy strategy = strategyMap.get(opType);
		if (strategy == null) {
			throw new IllegalArgumentException("[platform] [补偿调度] 未注册的 opType 策略: " + opType);
		}
		return strategy;
	}
}
