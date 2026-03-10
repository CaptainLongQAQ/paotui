-- 后台管理系统扩展持久化表

CREATE TABLE IF NOT EXISTS `usr_runner_punish` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `runner_id` bigint NOT NULL COMMENT '跑腿员ID',
  `punish_type` varchar(30) NOT NULL COMMENT '处罚类型',
  `score_delta` int NOT NULL DEFAULT 0 COMMENT '扣分值',
  `amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '扣款金额',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_runner_id` (`runner_id`),
  KEY `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿员处罚记录表';

CREATE TABLE IF NOT EXISTS `sys_param` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `param_key` varchar(100) NOT NULL COMMENT '参数键',
  `param_value` varchar(500) NOT NULL COMMENT '参数值',
  `param_name` varchar(100) DEFAULT NULL COMMENT '参数名称',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_param_key` (`param_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统参数表';

CREATE TABLE IF NOT EXISTS `sys_message_template` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `template_code` varchar(100) NOT NULL COMMENT '模板编码',
  `template_name` varchar(100) NOT NULL COMMENT '模板名称',
  `content` varchar(1000) NOT NULL COMMENT '模板内容',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_template_code` (`template_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息模板表';
