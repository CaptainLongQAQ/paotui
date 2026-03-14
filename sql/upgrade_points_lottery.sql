-- 积分抽奖功能升级脚本（兼容 MySQL 5.7 / 8.0）
-- 执行后请重启 admin-server

SET NAMES utf8mb4;

-- 1) 积分账户表
CREATE TABLE IF NOT EXISTS `mkt_point_account` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户积分账户表';

-- 2) 积分流水表
CREATE TABLE IF NOT EXISTS `mkt_point_ledger` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分流水表';

-- 2.1) 签到记录表
CREATE TABLE IF NOT EXISTS `mkt_point_sign_in_record` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分签到记录表';

-- 3) 抽奖活动表
CREATE TABLE IF NOT EXISTS `mkt_lottery_activity` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分抽奖活动表';

-- 4) 抽奖奖品池表
CREATE TABLE IF NOT EXISTS `mkt_lottery_prize` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分抽奖奖品池表';

-- 5) 抽奖记录表
CREATE TABLE IF NOT EXISTS `mkt_lottery_draw_record` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分抽奖记录表';

-- 6) 中奖发放记录表
CREATE TABLE IF NOT EXISTS `mkt_lottery_win_record` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='中奖发放记录表';
