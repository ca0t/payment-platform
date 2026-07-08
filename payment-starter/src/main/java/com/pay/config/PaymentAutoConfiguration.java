package com.pay.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ResourceLoader;

import javax.sql.DataSource;

/**
 * Payment SDK Spring Boot AutoConfiguration 入口。
 * <p>
 * 宿主项目只需在 pom.xml 引入 payment-adapter-starter，
 * Spring Boot 通过 META-INF/spring/AutoConfiguration.imports 自动加载本类。
 * 无需 @Import、@EnableXxx，零配置接入。
 * <p>
 * 核心能力：
 * 1. 复用宿主的 DataSource（@ConditionalOnMissingBean 保护，不重复创建连接池）
 * 2. 创建独立的 SqlSessionFactory，只扫描 com.pay.mapper，与宿主 Mapper 隔离
 * 3. 注册 MyMetaObjectHandler（自动填充 createdAt/updatedAt）
 */
@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "payment", name = "enabled", havingValue = "true", matchIfMissing = true)
@ComponentScan("com.pay")
@Import(PaymentMapperConfig.class)
@EnableConfigurationProperties(PaymentProperties.class)
public class PaymentAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean(PlatformMetaObjectHandler.class)
	public PlatformMetaObjectHandler platformMetaObjectHandler() {
		return new PlatformMetaObjectHandler();
	}

	/**
	 * 自动建表执行器。
	 * 条件：payment.db.auto-ddl=true（默认 true）。
	 * 宿主可通过 payment.db.auto-ddl=false 关闭，改为手动执行 DDL。
	 */
	@Bean
	@ConditionalOnMissingBean(PaymentDdlRunner.class)
	@ConditionalOnProperty(prefix = "payment.db", name = "auto-ddl", havingValue = "true", matchIfMissing = false)// 未配置时默认 false，即默认关闭
	public PaymentDdlRunner paymentDdlRunner(DataSource dataSource, ResourceLoader resourceLoader, PaymentProperties properties) {

		log.info("[platform] 自动建表执行器已注册，Schema 位置: {}", properties.getDb().getSchemaLocation());
		return new PaymentDdlRunner(dataSource, resourceLoader, properties);
	}


}
