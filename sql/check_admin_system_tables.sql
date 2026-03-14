-- 后台系统管理相关表结构自检脚本
-- 使用方式：
-- 1) 先确认数据库名（默认 yule_campus_errand）
-- 2) 在 MySQL 执行：source sql/check_admin_system_tables.sql;

SET @db_name = 'yule_campus_errand';

-- 1) 核心表是否存在
SELECT
  t.table_name AS table_name,
  CASE WHEN t.table_name IS NULL THEN 'MISSING' ELSE 'OK' END AS table_status
FROM (
  SELECT 'sys_admin' AS table_name UNION ALL
  SELECT 'sys_role' UNION ALL
  SELECT 'sys_menu' UNION ALL
  SELECT 'sys_admin_role' UNION ALL
  SELECT 'sys_role_menu' UNION ALL
  SELECT 'sys_login_log' UNION ALL
  SELECT 'sys_oper_log' UNION ALL
  SELECT 'sys_param' UNION ALL
  SELECT 'sys_message_template'
) AS expected
LEFT JOIN information_schema.tables t
  ON t.table_schema = @db_name
 AND t.table_name = expected.table_name;

-- 2) sys_role 关键字段检查（尤其 role_code）
SELECT
  c.column_name,
  c.column_type,
  c.is_nullable,
  c.column_default,
  c.column_key
FROM information_schema.columns c
WHERE c.table_schema = @db_name
  AND c.table_name = 'sys_role'
  AND c.column_name IN ('id', 'role_code', 'role_name', 'status', 'created_time', 'updated_time', 'deleted')
ORDER BY FIELD(c.column_name, 'id', 'role_code', 'role_name', 'status', 'created_time', 'updated_time', 'deleted');

-- 3) sys_role 唯一索引检查（uk_role_code）
SELECT
  s.index_name,
  GROUP_CONCAT(s.column_name ORDER BY s.seq_in_index) AS index_columns,
  s.non_unique
FROM information_schema.statistics s
WHERE s.table_schema = @db_name
  AND s.table_name = 'sys_role'
GROUP BY s.index_name, s.non_unique
ORDER BY s.index_name;
