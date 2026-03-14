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
            ensurePointLotteryTables(jdbcTemplate);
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

    private void ensurePointLotteryTables(JdbcTemplate jdbcTemplate) {
        ensureTable(jdbcTemplate, "mkt_point_account", """
            CREATE TABLE `mkt_point_account` (
              `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
              `user_id` bigint NOT NULL COMMENT '用户ID',
              `school_id` bigint NOT NULL COMMENT '学校ID',
              `campus_id` bigint NOT NULL COMMENT '校区ID',
              `available_points` int NOT NULL DEFAULT 0 COMMENT '可用积分',
              `total_earned_points` int NOT NULL DEFAULT 0 COMMENT '累计获得积分',
              `total_spent_points` int NOT NULL DEFAULT 0 COMMENT '累计消耗积分',
              `version` int NOT NULL DEFAULT 0 COMMENT '版本号',
              `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0停用',
              `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
              `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
              PRIMARY KEY (`id`),
              UNIQUE KEY `uk_user_school_campus` (`user_id`, `school_id`, `campus_id`),
              KEY `idx_school_campus` (`school_id`, `campus_id`),
              KEY `idx_user_id` (`user_id`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户积分账户表'
            """);

        ensureTable(jdbcTemplate, "mkt_point_ledger", """
            CREATE TABLE `mkt_point_ledger` (
              `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
              `account_id` bigint NOT NULL COMMENT '积分账户ID',
              `user_id` bigint NOT NULL COMMENT '用户ID',
              `school_id` bigint NOT NULL COMMENT '学校ID',
              `campus_id` bigint NOT NULL COMMENT '校区ID',
              `change_type` varchar(20) NOT NULL COMMENT '变更类型：EARN/SPEND/ADJUST',
              `biz_type` varchar(50) NOT NULL COMMENT '业务类型：ORDER_FINISH/LOTTERY_DRAW/ADMIN_ADJUST等',
              `biz_id` varchar(100) DEFAULT NULL COMMENT '业务ID',
              `points_delta` int NOT NULL COMMENT '积分变动值',
              `balance_before` int NOT NULL COMMENT '变更前余额',
              `balance_after` int NOT NULL COMMENT '变更后余额',
              `remark` varchar(255) DEFAULT NULL COMMENT '备注',
              `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              PRIMARY KEY (`id`),
              KEY `idx_user_created` (`user_id`, `created_time`),
              KEY `idx_school_campus_created` (`school_id`, `campus_id`, `created_time`),
              KEY `idx_biz` (`biz_type`, `biz_id`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分流水表'
            """);

        ensureTable(jdbcTemplate, "mkt_point_sign_in_record", """
            CREATE TABLE `mkt_point_sign_in_record` (
              `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
              `sign_no` varchar(50) NOT NULL COMMENT '签到单号',
              `user_id` bigint NOT NULL COMMENT '用户ID',
              `school_id` bigint NOT NULL COMMENT '学校ID',
              `campus_id` bigint NOT NULL COMMENT '校区ID',
              `sign_date` date NOT NULL COMMENT '签到日期',
              `reward_points` int NOT NULL DEFAULT 0 COMMENT '奖励积分',
              `continuous_days` int NOT NULL DEFAULT 1 COMMENT '连续签到天数快照',
              `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              PRIMARY KEY (`id`),
              UNIQUE KEY `uk_user_sign_date` (`user_id`, `school_id`, `campus_id`, `sign_date`),
              UNIQUE KEY `uk_sign_no` (`sign_no`),
              KEY `idx_user_created` (`user_id`, `created_time`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分签到记录表'
            """);

        ensureTable(jdbcTemplate, "mkt_lottery_activity", """
            CREATE TABLE `mkt_lottery_activity` (
              `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
              `activity_code` varchar(50) NOT NULL COMMENT '活动编码',
              `activity_name` varchar(100) NOT NULL COMMENT '活动名称',
              `school_id` bigint NOT NULL COMMENT '学校ID',
              `campus_id` bigint DEFAULT NULL COMMENT '校区ID，空表示学校下全部校区',
              `cost_points` int NOT NULL DEFAULT 10 COMMENT '单次抽奖消耗积分',
              `daily_limit_per_user` int NOT NULL DEFAULT 20 COMMENT '每人每日抽奖上限，0表示不限',
              `total_limit_per_user` int NOT NULL DEFAULT 0 COMMENT '每人总抽奖上限，0表示不限',
              `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
              `start_time` datetime NOT NULL COMMENT '开始时间',
              `end_time` datetime NOT NULL COMMENT '结束时间',
              `rule_json` text COMMENT '扩展规则JSON',
              `created_by` bigint DEFAULT NULL COMMENT '创建人管理员ID',
              `updated_by` bigint DEFAULT NULL COMMENT '更新人管理员ID',
              `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
              `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
              PRIMARY KEY (`id`),
              UNIQUE KEY `uk_activity_code` (`activity_code`),
              KEY `idx_school_status_time` (`school_id`, `status`, `start_time`, `end_time`),
              KEY `idx_campus_id` (`campus_id`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分抽奖活动表'
            """);

        ensureTable(jdbcTemplate, "mkt_lottery_prize", """
            CREATE TABLE `mkt_lottery_prize` (
              `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
              `activity_id` bigint NOT NULL COMMENT '活动ID',
              `prize_name` varchar(100) NOT NULL COMMENT '奖品名称',
              `prize_type` varchar(20) NOT NULL COMMENT '奖品类型：COUPON/POINTS/NONE',
              `prize_value` int NOT NULL DEFAULT 0 COMMENT '奖品值（积分值或折算值）',
              `coupon_template_id` bigint DEFAULT NULL COMMENT '优惠券模板ID（奖品类型为COUPON时）',
              `weight` int NOT NULL DEFAULT 1 COMMENT '中奖权重',
              `total_stock` int NOT NULL DEFAULT 0 COMMENT '总库存',
              `remain_stock` int NOT NULL DEFAULT 0 COMMENT '剩余库存',
              `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
              `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序号',
              `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
              `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
              PRIMARY KEY (`id`),
              KEY `idx_activity_status` (`activity_id`, `status`),
              KEY `idx_remain_stock` (`remain_stock`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分抽奖奖品池表'
            """);

        ensureTable(jdbcTemplate, "mkt_lottery_draw_record", """
            CREATE TABLE `mkt_lottery_draw_record` (
              `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
              `draw_no` varchar(50) NOT NULL COMMENT '抽奖单号',
              `request_id` varchar(80) NOT NULL COMMENT '请求幂等ID',
              `activity_id` bigint NOT NULL COMMENT '活动ID',
              `user_id` bigint NOT NULL COMMENT '用户ID',
              `school_id` bigint NOT NULL COMMENT '学校ID',
              `campus_id` bigint NOT NULL COMMENT '校区ID',
              `cost_points` int NOT NULL DEFAULT 0 COMMENT '本次消耗积分',
              `is_win` tinyint NOT NULL DEFAULT 0 COMMENT '是否中奖：1是 0否',
              `prize_id` bigint DEFAULT NULL COMMENT '奖品ID',
              `prize_name` varchar(100) DEFAULT NULL COMMENT '奖品名称快照',
              `prize_type` varchar(20) DEFAULT NULL COMMENT '奖品类型快照',
              `prize_value` int DEFAULT NULL COMMENT '奖品值快照',
              `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              PRIMARY KEY (`id`),
              UNIQUE KEY `uk_draw_no` (`draw_no`),
              UNIQUE KEY `uk_request_id` (`request_id`),
              KEY `idx_user_created` (`user_id`, `created_time`),
              KEY `idx_activity_created` (`activity_id`, `created_time`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分抽奖记录表'
            """);

        ensureTable(jdbcTemplate, "mkt_lottery_win_record", """
            CREATE TABLE `mkt_lottery_win_record` (
              `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
              `draw_record_id` bigint NOT NULL COMMENT '抽奖记录ID',
              `activity_id` bigint NOT NULL COMMENT '活动ID',
              `prize_id` bigint DEFAULT NULL COMMENT '奖品ID',
              `user_id` bigint NOT NULL COMMENT '用户ID',
              `school_id` bigint NOT NULL COMMENT '学校ID',
              `campus_id` bigint NOT NULL COMMENT '校区ID',
              `prize_name` varchar(100) NOT NULL COMMENT '奖品名称',
              `prize_type` varchar(20) NOT NULL COMMENT '奖品类型',
              `prize_value` int NOT NULL DEFAULT 0 COMMENT '奖品值',
              `deliver_status` tinyint NOT NULL DEFAULT 0 COMMENT '发放状态：0待发放 1已发放 2发放失败',
              `deliver_type` varchar(20) DEFAULT NULL COMMENT '发放方式：COUPON/POINTS/NONE',
              `deliver_payload` varchar(255) DEFAULT NULL COMMENT '发放结果信息',
              `delivered_time` datetime DEFAULT NULL COMMENT '发放时间',
              `expire_time` datetime DEFAULT NULL COMMENT '奖品过期时间',
              `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
              PRIMARY KEY (`id`),
              KEY `idx_user_status` (`user_id`, `deliver_status`),
              KEY `idx_draw_record_id` (`draw_record_id`),
              KEY `idx_activity_id` (`activity_id`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='中奖发放记录表'
            """);
    }

    private void ensureTable(JdbcTemplate jdbcTemplate, String tableName, String createSql) {
        Integer exists = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
            Integer.class,
            tableName
        );
        if (exists != null && exists > 0) {
            return;
        }
        jdbcTemplate.execute(createSql);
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
