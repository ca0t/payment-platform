package com.pay.scheduler;

import com.pay.service.inbox.PlatformResultInboxConsumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 结果入箱消费调度器。
 *
 * <p>职责：周期性拉取回调和补偿入箱事件，交给消费器统一推进状态机和副作用。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "payment.result-inbox", name = "consumer-enabled", havingValue = "true")
public class PlatformResultInboxConsumerScheduler {

	private final PlatformResultInboxConsumer platformResultInboxConsumer;

	/**
	 * 周期性消费入箱事件。
	 */
	@Scheduled(fixedDelayString = "${payment.result-inbox.consume-delay-ms:30000}")
	public void consume() {
		platformResultInboxConsumer.consumeBatch();
	}
}
