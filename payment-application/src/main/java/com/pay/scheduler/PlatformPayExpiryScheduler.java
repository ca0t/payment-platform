package com.pay.scheduler;

import com.pay.service.pay.PlatformPaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 支付超时关闭调度器。
 *
 * <p>职责：
 * <ul>
 *   <li>应用启动后恢复历史已过期但未收口的支付单。</li>
 *   <li>定时扫描新过期支付单并执行自动关闭。</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlatformPayExpiryScheduler {

    private final PlatformPaymentService platformPaymentService;

    @Value("${payment.pay-expiry.poll-size:100}")
    private int pollSize;

	/**
	 * 应用启动后执行一次支付超时恢复。
	 */
    @EventListener(ApplicationReadyEvent.class)
    public void recoverExpiredPaysOnStartup() {
        int closedCount = platformPaymentService.closeExpiredPays(pollSize);
        if (closedCount > 0) {
            log.info("[platform] [支付超时恢复] 启动恢复完成，已关闭 {} 笔超时支付单", closedCount);
        }
    }

	/**
	 * 定时扫描并关闭超时支付单。
	 */
    @Scheduled(fixedDelayString = "${payment.pay-expiry.fixed-delay-ms:30000}")
    public void closeExpiredPays() {
        int closedCount = platformPaymentService.closeExpiredPays(pollSize);
        if (closedCount > 0) {
            log.info("[platform] [支付超时扫描] 本轮已关闭 {} 笔超时支付单", closedCount);
        }
    }
}
