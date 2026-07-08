package com.pay.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 启用调度器，让 CompensationScheduler（在 payment-core 中）的 @Scheduled 生效。
 * 通过 @Import 引入，与宿主的 @EnableScheduling 互不干扰。
 */
@Configuration
@EnableScheduling
public class PaymentSchedulerConfig {
}
