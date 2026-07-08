package com.pay.config;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.github.pagehelper.PageInterceptor;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.mapper.MapperScannerConfigurer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.util.Properties;

/**
 * Payment SDK 专属 MyBatis-Plus 配置。
 *
 * <pre>
 * 核心目标：与宿主的 SqlSessionFactory 完全隔离，互不干扰：
 *   宿主 Mapper：扫描 com.business.mapper（由宿主自己配置）
 *   Payment Mapper：扫描 com.pay.mapper（由本类配置）
 *
 * 两套 SqlSessionFactory 共用同一个 DataSource（连接池），
 * 不额外建立连接池，不增加宿主资源开销。
 * </pre>
 */
@Configuration
public class PaymentMapperConfig {

    /**
     * Payment 专属 SqlSessionFactory。
     * Bean 名称加 "payment" 前缀，避免与宿主的 sqlSessionFactory 冲突。
     */
    @Bean(name = "paymentSqlSessionFactory", autowireCandidate = false)
    @ConditionalOnMissingBean(name = "paymentSqlSessionFactory")
    public SqlSessionFactory paymentSqlSessionFactory(
            DataSource dataSource,
            PlatformMetaObjectHandler platformMetaObjectHandler,
            Environment environment
    ) throws Exception {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();

        // 复用宿主 DataSource，不自己建连接池
        factory.setDataSource(dataSource);

        // 只加载 Payment 自己的 Mapper XML（在 jar 包内）
        factory.setMapperLocations(
                new PathMatchingResourcePatternResolver()
                        .getResources("classpath*:mapper/*.xml")
        );

        // 实体类别名包，让 XML 里的 resultType 可以直接写 payOrderDO
        factory.setTypeAliasesPackage("com.pay.domain.entity");

        // MyBatis-Plus 配置
        com.baomidou.mybatisplus.core.MybatisConfiguration config =
                new com.baomidou.mybatisplus.core.MybatisConfiguration();
        config.setMapUnderscoreToCamelCase(true);   // 下划线转驼峰
        config.setCacheEnabled(false);
        config.setDefaultStatementTimeout(30);
        factory.setConfiguration(config);

        // 注入全局配置（主键策略 = INPUT，由业务层自己生成 ID）
        com.baomidou.mybatisplus.core.config.GlobalConfig globalConfig =
                new com.baomidou.mybatisplus.core.config.GlobalConfig();
        com.baomidou.mybatisplus.core.config.GlobalConfig.DbConfig dbConfig =
                new com.baomidou.mybatisplus.core.config.GlobalConfig.DbConfig();
        dbConfig.setIdType(com.baomidou.mybatisplus.annotation.IdType.INPUT);
        globalConfig.setDbConfig(dbConfig);
        // 使用 Spring 容器中的处理器，避免宿主项目引入后因扫描/实例化时机导致未生效
        globalConfig.setMetaObjectHandler(platformMetaObjectHandler);
        factory.setGlobalConfig(globalConfig);
        factory.setPlugins(new Interceptor[]{paymentPageInterceptor(environment)});

        return factory.getObject();
    }

    /**
     * Payment 专属 Mapper 扫描。
     * 绑定到 paymentSqlSessionFactory，只扫描 com.pay.mapper 包。
     */
    @Bean
    @ConditionalOnMissingBean(name = "paymentMapperScannerConfigurer")
    public MapperScannerConfigurer paymentMapperScannerConfigurer() {
        MapperScannerConfigurer configurer = new MapperScannerConfigurer();
        configurer.setBasePackage("com.pay.mapper");
        configurer.setSqlSessionFactoryBeanName("paymentSqlSessionFactory");
        return configurer;
    }

    private PageInterceptor paymentPageInterceptor(Environment environment) {
        PageInterceptor interceptor = new PageInterceptor();
        interceptor.setProperties(paymentPageHelperProperties(environment));
        return interceptor;
    }

    private Properties paymentPageHelperProperties(Environment environment) {
        Properties properties = new Properties();
        properties.setProperty("helperDialect", getPageHelperProperty(environment, "helperDialect", "mysql"));
        properties.setProperty("reasonable", getPageHelperProperty(environment, "reasonable", "true"));
        properties.setProperty("supportMethodsArguments", getPageHelperProperty(environment, "supportMethodsArguments", "true"));
        properties.setProperty("params", getPageHelperProperty(environment, "params", "count=countSql"));
        return properties;
    }

    private String getPageHelperProperty(Environment environment, String name, String defaultValue) {
        String value = environment.getProperty("pagehelper." + name);
        return value == null ? defaultValue : value;
    }
}
