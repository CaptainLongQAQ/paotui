-- 多学校架构升级脚本（兼容 MySQL 5.7 / 8.0）
-- 执行说明：
-- 1) 在业务低峰执行
-- 2) 可重复执行（幂等）
-- 3) 执行后重启 admin-server

SET NAMES utf8mb4;

-- 1) 学校主表
CREATE TABLE IF NOT EXISTS `base_school` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `school_code` varchar(50) NOT NULL COMMENT '学校编码',
  `school_name` varchar(100) NOT NULL COMMENT '学校名称',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_school_code` (`school_code`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学校表';

-- 2) base_campus 增加 school_id 字段与索引（兼容旧版本 MySQL）
SET @has_base_campus_school_id := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'base_campus'
    AND COLUMN_NAME = 'school_id'
);
SET @sql := IF(
  @has_base_campus_school_id = 0,
  'ALTER TABLE `base_campus` ADD COLUMN `school_id` bigint DEFAULT NULL COMMENT ''学校ID'' AFTER `id`',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_base_campus_school_idx := (
  SELECT COUNT(1)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'base_campus'
    AND INDEX_NAME = 'idx_school_id'
);
SET @sql := IF(
  @has_base_campus_school_idx = 0,
  'ALTER TABLE `base_campus` ADD INDEX `idx_school_id` (`school_id`)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3) sys_admin 增加 school_id 字段与索引（兼容旧版本 MySQL）
SET @has_sys_admin_school_id := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_admin'
    AND COLUMN_NAME = 'school_id'
);
SET @sql := IF(
  @has_sys_admin_school_id = 0,
  'ALTER TABLE `sys_admin` ADD COLUMN `school_id` bigint DEFAULT NULL COMMENT ''归属学校ID'' AFTER `email`',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_sys_admin_school_idx := (
  SELECT COUNT(1)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_admin'
    AND INDEX_NAME = 'idx_school_id'
);
SET @sql := IF(
  @has_sys_admin_school_idx = 0,
  'ALTER TABLE `sys_admin` ADD INDEX `idx_school_id` (`school_id`)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4) 初始化默认学校
INSERT INTO `base_school` (`school_code`, `school_name`, `status`, `created_time`, `updated_time`, `deleted`)
SELECT 'YULE_MAIN', '默认校园', 1, NOW(), NOW(), 0
WHERE NOT EXISTS (SELECT 1 FROM `base_school`);

-- 5) 回填历史数据：校区 -> 默认学校
UPDATE `base_campus`
SET `school_id` = (SELECT `id` FROM `base_school` ORDER BY `id` ASC LIMIT 1)
WHERE `school_id` IS NULL;

-- 6) 回填历史数据：非超级管理员 -> 默认学校（可按实际业务再调整）
UPDATE `sys_admin`
SET `school_id` = (SELECT `id` FROM `base_school` ORDER BY `id` ASC LIMIT 1)
WHERE `school_id` IS NULL
  AND `username` <> 'admin';
