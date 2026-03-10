package com.yule.admin.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class SchemaCompatConfig {

    @Bean
    public CommandLineRunner schemaCompatRunner(JdbcTemplate jdbcTemplate) {
        return args -> {
            ensureCouponTemplateColumns(jdbcTemplate);
            ensureCouponIssueLogTable(jdbcTemplate);
        };
    }

    private void ensureCouponTemplateColumns(JdbcTemplate jdbcTemplate) {
        ensureColumn(jdbcTemplate, "mkt_coupon_template", "coupon_desc",
            "`coupon_desc` varchar(255) DEFAULT NULL COMMENT '优惠券说明' AFTER `coupon_type`");
        ensureColumn(jdbcTemplate, "mkt_coupon_template", "discount_rate",
            "`discount_rate` decimal(5,2) DEFAULT NULL COMMENT '折扣值，最多10折' AFTER `discount_amount`");
        ensureColumn(jdbcTemplate, "mkt_coupon_template", "max_discount_amount",
            "`max_discount_amount` decimal(10,2) DEFAULT NULL COMMENT '折扣券最高减免金额' AFTER `discount_rate`");
        ensureColumn(jdbcTemplate, "mkt_coupon_template", "per_user_limit",
            "`per_user_limit` int NOT NULL DEFAULT 1 COMMENT '每人限领数量' AFTER `used_count`");
        ensureColumn(jdbcTemplate, "mkt_coupon_template", "applicable_range_type",
            "`applicable_range_type` varchar(30) NOT NULL DEFAULT 'ALL' COMMENT '适用范围：ALL/SERVICE/GOODS' AFTER `service_scope_json`");
        ensureColumn(jdbcTemplate, "mkt_coupon_template", "applicable_range_json",
            "`applicable_range_json` json DEFAULT NULL COMMENT '适用商品或服务范围明细' AFTER `applicable_range_type`");
    }

    private void ensureCouponIssueLogTable(JdbcTemplate jdbcTemplate) {
        Integer exists = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
            Integer.class,
            "mkt_coupon_issue_log"
        );
        if (exists != null && exists > 0) {
            return;
        }
        jdbcTemplate.execute("""
            CREATE TABLE `mkt_coupon_issue_log` (
              `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
              `template_id` bigint NOT NULL COMMENT '优惠券模板ID',
              `batch_no` varchar(50) NOT NULL COMMENT '发放批次号',
              `issue_mode` varchar(30) NOT NULL COMMENT '发放模式',
              `task_status` varchar(30) NOT NULL COMMENT '任务状态',
              `target_count` int NOT NULL DEFAULT 0 COMMENT '目标用户数',
              `success_count` int NOT NULL DEFAULT 0 COMMENT '成功数',
              `fail_count` int NOT NULL DEFAULT 0 COMMENT '失败数',
              `progress_percent` int NOT NULL DEFAULT 0 COMMENT '进度百分比',
              `stock_before` int NOT NULL DEFAULT 0 COMMENT '发放前库存',
              `stock_after` int NOT NULL DEFAULT 0 COMMENT '发放后库存',
              `filters_json` json DEFAULT NULL COMMENT '筛选条件',
              `target_user_ids_json` json DEFAULT NULL COMMENT '目标用户ID列表',
              `notify_channels_json` json DEFAULT NULL COMMENT '通知渠道',
              `failure_details_json` json DEFAULT NULL COMMENT '失败明细',
              `created_by` bigint DEFAULT NULL COMMENT '创建管理员ID',
              `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
              `finished_time` datetime DEFAULT NULL COMMENT '完成时间',
              PRIMARY KEY (`id`),
              UNIQUE KEY `uk_batch_no` (`batch_no`),
              KEY `idx_template_id` (`template_id`),
              KEY `idx_task_status` (`task_status`),
              KEY `idx_created_time` (`created_time`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券发放日志表'
            """);
    }

    private void ensureColumn(JdbcTemplate jdbcTemplate, String tableName, String columnName, String columnDefinition) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
            Integer.class,
            tableName,
            columnName
        );
        if (count != null && count == 0) {
            jdbcTemplate.execute("ALTER TABLE `" + tableName + "` ADD COLUMN " + columnDefinition);
        }
    }
}