package com.pay.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Payment SDK 配置项，对应宿主 application.yml 中的 payment.* 节点。
 * IDE 会自动提示这些配置项（由 spring-boot-configuration-processor 生成元数据）。
 */
@Data
@ConfigurationProperties(prefix = "payment")
public class PaymentProperties {

    /** AES-256 密钥（32位十六进制），用于加密存储银行卡号、协议号等敏感字段 */
    private String aesKey = "00000000000000000000000000000000";

    /** 幂等配置 */
    private Idempotent idempotent = new Idempotent();

    /** 补偿任务配置 */
    private Compensation compensation = new Compensation();

    /** 结果入箱配置 */
    private ResultInbox resultInbox = new ResultInbox();

    /** 管理后台配置 */
    private Admin admin = new Admin();

    /** 数据库配置 */
    private Db db = new Db();

    /** 插件配置 */
    private Plugin plugin = new Plugin();

    @Data
    public static class Idempotent {
        /** Redis 幂等 key 的过期时间（小时），默认 168 小时（7天） */
        private long redisTtlHours = 168;
    }

    @Data
    public static class Compensation {
        /** 是否开启补偿任务注册和调度 */
        private boolean enabled = true;
        /** 指数退避间隔（秒），逗号分隔 */
        private String retryIntervals = "30,60,120,300,600,1800,3600";
        /** 最大重试次数，超限后状态变为 EXHAUSTED，需人工介入 */
        private int maxRetry = 10;
        /** 每次调度器扫描的最大任务数 */
        private int pollSize = 100;
    }

    @Data
    public static class ResultInbox {
        /** 当前服务是否消费结果入箱事件 */
        private boolean consumerEnabled = false;
    }

    @Data
    public static class Admin {
        /** 是否启用管理后台接口（/payment-admin/**） */
        private boolean enabled = false;
        /** 管理后台路径前缀 */
        private String pathPrefix = "/payment-admin";
    }

    @Data
    public static class Db {
        /**
         * 是否在启动时自动建表。
         * true  = 执行内置 payment-schema.sql（CREATE TABLE IF NOT EXISTS，幂等安全）
         * false = 不自动建表，需手动执行 DDL（推荐生产环境使用）
         */
        private boolean autoDdl = false;

        /**
         * 自动建表的 DDL 文件路径（一般不需要修改）。
         * 支持 classpath: 前缀。
         */
        private String schemaLocation = "classpath:com/pay/db/payment-schema.sql";
    }

    @Data
    public static class Plugin {
        /** 是否启用外部插件目录扫描 */
        private boolean enabled = true;

        /** 插件目录，支持相对路径和绝对路径 */
        private String dir = "plugins";

        /** 启动扫描失败时是否快速失败 */
        private boolean failFast = false;
    }
}
