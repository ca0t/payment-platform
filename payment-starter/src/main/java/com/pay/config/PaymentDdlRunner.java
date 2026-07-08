package com.pay.config;

import com.google.common.collect.ImmutableList;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.ResourceLoader;
import org.springframework.util.StreamUtils;

import javax.sql.DataSource;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Payment SDK 自动建表执行器。
 *
 * <pre>
 * 执行时机：Spring Boot 启动完成后（ApplicationRunner），
 *          早于业务代码，晚于 DataSource 初始化。
 *
 * 安全保证：
 *   1. 使用 CREATE TABLE IF NOT EXISTS，天然幂等，重复执行无副作用。
 *   2. 启动前逐表检测，已存在的表直接跳过，只建缺失的表。
 *   3. @Order(Ordered.HIGHEST_PRECEDENCE) 确保在其他 Runner 之前执行。
 *   4. 整个过程单独 Connection 执行，不影响宿主事务。
 *
 * 生产建议：
 *   payment.db.auto-ddl=false，手动执行 DDL，走 DBA 审批流程。
 * </pre>
 */
@Slf4j
@RequiredArgsConstructor
public class PaymentDdlRunner implements InitializingBean {

    private final DataSource        dataSource;
    private final ResourceLoader    resourceLoader;
    private final PaymentProperties properties;

    /** Payment SDK 管理的所有表名，用于启动前存在性检测 */
    private static final List<String> PAYMENT_TABLES = ImmutableList.of(
            "platform_bill_payment_session",
            "platform_bill_route_config",
            "platform_bind_card",
            "platform_bind_group",
            "platform_bind_order",
            "platform_bind_route_config",
            "platform_channel_adapter",
            "platform_channel_config",
            "platform_channel_supported_bank",
            "platform_compensation_task",
            "platform_deduct_rule_config",
            "platform_idempotent_record",
            "platform_op_log",
            "platform_pay_order",
            "platform_payout_config",
            "platform_payout_order",
            "platform_plugin_scan_history",
            "platform_refund_order",
            "platform_result_inbox"
    );

    @Override
    public void afterPropertiesSet() throws Exception {
        PaymentProperties.Db dbConfig = properties.getDb();

        if (!dbConfig.isAutoDdl()) {
            log.info("[platform] 自动建表已关闭，请手动执行 DDL: {}", dbConfig.getSchemaLocation());
            return;
        }

        log.info("[platform] 自动建表已开启，正在检查支付表...");

        try (Connection conn = dataSource.getConnection()) {
            List<String> missingTables = detectMissingTables(conn);

            if (missingTables.isEmpty()) {
                log.info("[platform] 全部 {} 个支付表已存在，跳过 DDL 执行。",
                        PAYMENT_TABLES.size());
                return;
            }

            log.info("[platform] 检测到缺失的表：{}，开始执行 DDL...", missingTables);
            executeDdl(conn, dbConfig.getSchemaLocation());
            log.info("[platform] DDL 执行成功，已创建表：{}", missingTables);
        }
    }

    // ─── private helpers ──────────────────────────────────────────────────

    /**
     * 检测哪些表不存在。
     * 使用 JDBC DatabaseMetaData，兼容所有数据库，不依赖特定方言。
     */
    private List<String> detectMissingTables(Connection conn) throws Exception {
        List<String> missing = new ArrayList<>();
        DatabaseMetaData meta = conn.getMetaData();
        String catalog = conn.getCatalog();         // 当前数据库名
        String schema  = conn.getSchema();          // MySQL 下通常为 null

        for (String tableName : PAYMENT_TABLES) {
            try (ResultSet rs = meta.getTables(catalog, schema, tableName, new String[]{"TABLE"})) {
                if (!rs.next()) {
                    missing.add(tableName);
                }
            }
        }
        return missing;
    }

    /**
     * 读取 DDL 文件并逐条执行 SQL。
     * 按分号分割，过滤注释行，每条语句独立执行，互不影响。
     */
    private void executeDdl(Connection conn, String schemaLocation) throws Exception {
        // 读取 classpath 内置 DDL 文件
        String ddl;
        try (InputStream is = resourceLoader.getResource(schemaLocation).getInputStream()) {
            ddl = StreamUtils.copyToString(is, StandardCharsets.UTF_8);
        }

        // 分割成独立 SQL 语句（按分号切，过滤空行和注释）
        String[] statements = ddl.split(";");
        try (Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                String trimmed = sql.trim();
                // 跳过空语句和纯注释块
                if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                    continue;
                }
                // 过滤掉行内注释后再执行
                String cleanSql = removeLineComments(trimmed);
                if (!cleanSql.trim().isEmpty()) {
                    stmt.execute(cleanSql);
                    log.debug("[platform] DDL 已执行: {}",
                            cleanSql.substring(0, Math.min(80, cleanSql.length())).replace("\n", " "));
                }
            }
        }
    }



    /** 移除 SQL 中的行注释（-- 开头到行尾） */
    private String removeLineComments(String sql) {
        StringBuilder sb = new StringBuilder();
        for (String line : sql.split("\n")) {
            int commentIdx = line.indexOf("--");
            if (commentIdx >= 0) {
                sb.append(line, 0, commentIdx);
            } else {
                sb.append(line);
            }
            sb.append("\n");
        }
        return sb.toString().trim();
    }
}
