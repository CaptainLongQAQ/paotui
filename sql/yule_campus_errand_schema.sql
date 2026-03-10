-- 校园跑腿项目初始化建表脚本
-- 适用数据库：MySQL 8.x
-- 执行方式：mysql -uroot -p < yule_campus_errand_schema.sql

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS `yule_campus_errand`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `yule_campus_errand`;

-- ----------------------------
-- 删除旧表（便于重复执行）
-- ----------------------------
DROP TABLE IF EXISTS `sys_file`;
DROP TABLE IF EXISTS `sys_message`;
DROP TABLE IF EXISTS `mkt_notice`;
DROP TABLE IF EXISTS `mkt_banner`;
DROP TABLE IF EXISTS `mkt_coupon_issue_log`;
DROP TABLE IF EXISTS `mkt_user_coupon`;
DROP TABLE IF EXISTS `mkt_coupon_template`;
DROP TABLE IF EXISTS `afs_comment`;
DROP TABLE IF EXISTS `afs_complaint_log`;
DROP TABLE IF EXISTS `afs_complaint`;
DROP TABLE IF EXISTS `pay_refund`;
DROP TABLE IF EXISTS `pay_payment`;
DROP TABLE IF EXISTS `ord_order_assign`;
DROP TABLE IF EXISTS `ord_order_log`;
DROP TABLE IF EXISTS `ord_order_custom`;
DROP TABLE IF EXISTS `ord_order_delivery`;
DROP TABLE IF EXISTS `ord_order_buy`;
DROP TABLE IF EXISTS `ord_order_takeout`;
DROP TABLE IF EXISTS `ord_order_express`;
DROP TABLE IF EXISTS `ord_order`;
DROP TABLE IF EXISTS `usr_runner_withdraw`;
DROP TABLE IF EXISTS `usr_runner_income`;
DROP TABLE IF EXISTS `usr_runner_account`;
DROP TABLE IF EXISTS `usr_runner_profile`;
DROP TABLE IF EXISTS `usr_runner_apply`;
DROP TABLE IF EXISTS `usr_user_address`;
DROP TABLE IF EXISTS `usr_user_realname`;
DROP TABLE IF EXISTS `usr_user`;
DROP TABLE IF EXISTS `base_pricing_rule`;
DROP TABLE IF EXISTS `base_service_type`;
DROP TABLE IF EXISTS `base_building`;
DROP TABLE IF EXISTS `base_area`;
DROP TABLE IF EXISTS `base_campus`;
DROP TABLE IF EXISTS `sys_oper_log`;
DROP TABLE IF EXISTS `sys_login_log`;
DROP TABLE IF EXISTS `sys_role_menu`;
DROP TABLE IF EXISTS `sys_admin_role`;
DROP TABLE IF EXISTS `sys_menu`;
DROP TABLE IF EXISTS `sys_role`;
DROP TABLE IF EXISTS `sys_admin`;

-- ----------------------------
-- 系统管理表
-- ----------------------------
CREATE TABLE `sys_admin` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(50) NOT NULL COMMENT '登录账号',
  `password` varchar(255) NOT NULL COMMENT '加密密码',
  `nickname` varchar(50) NOT NULL COMMENT '管理员昵称',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='后台管理员表';

CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码',
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

CREATE TABLE `sys_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父级菜单ID',
  `menu_type` varchar(20) NOT NULL COMMENT '目录/菜单/按钮',
  `menu_name` varchar(50) NOT NULL COMMENT '名称',
  `permission_code` varchar(100) DEFAULT NULL COMMENT '权限标识',
  `path` varchar(200) DEFAULT NULL COMMENT '路由路径',
  `component` varchar(200) DEFAULT NULL COMMENT '组件路径',
  `icon` varchar(100) DEFAULT NULL COMMENT '图标',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序',
  `visible` tinyint NOT NULL DEFAULT 1 COMMENT '是否显示：1是 0否',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单权限表';

CREATE TABLE `sys_admin_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `admin_id` bigint NOT NULL COMMENT '管理员ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admin_role` (`admin_id`, `role_id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理员角色关联表';

CREATE TABLE `sys_role_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`, `menu_id`),
  KEY `idx_menu_id` (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联表';

CREATE TABLE `sys_login_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `admin_id` bigint DEFAULT NULL COMMENT '管理员ID',
  `username` varchar(50) DEFAULT NULL COMMENT '登录账号',
  `login_ip` varchar(64) DEFAULT NULL COMMENT '登录IP',
  `login_location` varchar(100) DEFAULT NULL COMMENT '登录地点',
  `user_agent` varchar(255) DEFAULT NULL COMMENT '设备信息',
  `login_result` tinyint NOT NULL DEFAULT 0 COMMENT '登录结果：1成功 0失败',
  `fail_reason` varchar(255) DEFAULT NULL COMMENT '失败原因',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
  PRIMARY KEY (`id`),
  KEY `idx_admin_id` (`admin_id`),
  KEY `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='登录日志表';

CREATE TABLE `sys_oper_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `admin_id` bigint DEFAULT NULL COMMENT '操作人ID',
  `module_name` varchar(50) NOT NULL COMMENT '模块名称',
  `biz_type` varchar(50) NOT NULL COMMENT '业务类型',
  `request_method` varchar(20) DEFAULT NULL COMMENT '请求方法',
  `request_uri` varchar(255) DEFAULT NULL COMMENT '请求路径',
  `request_param` text COMMENT '请求参数',
  `response_data` text COMMENT '响应摘要',
  `oper_ip` varchar(64) DEFAULT NULL COMMENT '操作IP',
  `oper_result` tinyint NOT NULL DEFAULT 1 COMMENT '操作结果：1成功 0失败',
  `error_msg` varchar(500) DEFAULT NULL COMMENT '异常信息',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_admin_id` (`admin_id`),
  KEY `idx_module_name` (`module_name`),
  KEY `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';

-- ----------------------------
-- 基础数据表
-- ----------------------------
CREATE TABLE `base_campus` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `campus_code` varchar(50) NOT NULL COMMENT '校区编码',
  `campus_name` varchar(100) NOT NULL COMMENT '校区名称',
  `city_name` varchar(50) DEFAULT NULL COMMENT '所在城市',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_campus_code` (`campus_code`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='校区表';

CREATE TABLE `base_area` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `campus_id` bigint NOT NULL COMMENT '校区ID',
  `area_code` varchar(50) NOT NULL COMMENT '区域编码',
  `area_name` varchar(100) NOT NULL COMMENT '区域名称',
  `area_type` varchar(30) NOT NULL COMMENT '区域类型：宿舍/教学区/快递点/校门',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_area_code` (`campus_id`, `area_code`),
  KEY `idx_campus_id` (`campus_id`),
  KEY `idx_area_type` (`area_type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='服务区域表';

CREATE TABLE `base_building` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `campus_id` bigint NOT NULL COMMENT '校区ID',
  `area_id` bigint NOT NULL COMMENT '区域ID',
  `building_code` varchar(50) NOT NULL COMMENT '楼栋编码',
  `building_name` varchar(100) NOT NULL COMMENT '楼栋名称',
  `building_type` varchar(30) NOT NULL COMMENT '楼栋类型：宿舍楼/教学楼/驿站/校门/商铺',
  `floor_count` int DEFAULT NULL COMMENT '楼层数',
  `address_detail` varchar(255) DEFAULT NULL COMMENT '详细地址',
  `lng` decimal(10,6) DEFAULT NULL COMMENT '经度',
  `lat` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_building_code` (`campus_id`, `building_code`),
  KEY `idx_area_id` (`area_id`),
  KEY `idx_building_type` (`building_type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='楼栋地点表';

CREATE TABLE `base_service_type` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `service_code` varchar(50) NOT NULL COMMENT '服务编码',
  `service_name` varchar(50) NOT NULL COMMENT '服务名称',
  `icon_url` varchar(255) DEFAULT NULL COMMENT '图标地址',
  `description` varchar(255) DEFAULT NULL COMMENT '描述',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_code` (`service_code`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='服务类型表';

CREATE TABLE `base_pricing_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `campus_id` bigint NOT NULL COMMENT '校区ID',
  `service_type_id` bigint NOT NULL COMMENT '服务类型ID',
  `rule_name` varchar(100) NOT NULL COMMENT '规则名称',
  `base_fee` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '基础费用',
  `distance_fee_json` json DEFAULT NULL COMMENT '距离收费规则',
  `weight_fee_json` json DEFAULT NULL COMMENT '重量收费规则',
  `floor_fee_json` json DEFAULT NULL COMMENT '楼层收费规则',
  `night_fee` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '夜间加价',
  `peak_fee` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '高峰加价',
  `urgent_fee` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '加急费',
  `min_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '最低收费',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `effective_start_time` datetime DEFAULT NULL COMMENT '生效开始时间',
  `effective_end_time` datetime DEFAULT NULL COMMENT '生效结束时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  KEY `idx_campus_id` (`campus_id`),
  KEY `idx_service_type_id` (`service_type_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='价格规则表';

-- ----------------------------
-- 用户与跑腿员表
-- ----------------------------
CREATE TABLE `usr_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_no` varchar(50) NOT NULL COMMENT '用户编号',
  `nickname` varchar(100) DEFAULT NULL COMMENT '昵称',
  `avatar_url` varchar(255) DEFAULT NULL COMMENT '头像',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `gender` tinyint DEFAULT 0 COMMENT '性别：0未知 1男 2女',
  `wechat_openid` varchar(100) DEFAULT NULL COMMENT '小程序openid',
  `wechat_unionid` varchar(100) DEFAULT NULL COMMENT '微信unionid',
  `campus_id` bigint DEFAULT NULL COMMENT '默认校区ID',
  `user_type` varchar(20) NOT NULL DEFAULT 'student' COMMENT '用户类型：student/runner',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_no` (`user_no`),
  UNIQUE KEY `uk_phone` (`phone`),
  UNIQUE KEY `uk_wechat_openid` (`wechat_openid`),
  KEY `idx_campus_id` (`campus_id`),
  KEY `idx_status` (`status`),
  KEY `idx_user_type` (`user_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='小程序用户表';

CREATE TABLE `usr_user_realname` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `real_name` varchar(50) NOT NULL COMMENT '真实姓名',
  `student_no` varchar(50) DEFAULT NULL COMMENT '学号',
  `id_card_no` varchar(64) DEFAULT NULL COMMENT '加密身份证号',
  `student_card_img` varchar(255) DEFAULT NULL COMMENT '学生证图片',
  `id_card_front_img` varchar(255) DEFAULT NULL COMMENT '身份证正面图片',
  `id_card_back_img` varchar(255) DEFAULT NULL COMMENT '身份证反面图片',
  `verify_status` tinyint NOT NULL DEFAULT 0 COMMENT '认证状态：0未认证 1审核中 2通过 3驳回',
  `reject_reason` varchar(255) DEFAULT NULL COMMENT '驳回原因',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  KEY `idx_verify_status` (`verify_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户实名表';

CREATE TABLE `usr_user_address` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `campus_id` bigint NOT NULL COMMENT '校区ID',
  `area_id` bigint NOT NULL COMMENT '区域ID',
  `building_id` bigint NOT NULL COMMENT '楼栋ID',
  `room_no` varchar(50) DEFAULT NULL COMMENT '房间号',
  `contact_name` varchar(50) NOT NULL COMMENT '联系人',
  `contact_phone` varchar(20) NOT NULL COMMENT '联系电话',
  `tag_name` varchar(30) DEFAULT NULL COMMENT '地址标签',
  `is_default` tinyint NOT NULL DEFAULT 0 COMMENT '是否默认地址：1是 0否',
  `detail_address` varchar(255) DEFAULT NULL COMMENT '详细地址',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_user_default` (`user_id`, `is_default`),
  KEY `idx_campus_id` (`campus_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户地址表';

CREATE TABLE `usr_runner_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `real_name` varchar(50) NOT NULL COMMENT '真实姓名',
  `phone` varchar(20) NOT NULL COMMENT '手机号',
  `student_no` varchar(50) DEFAULT NULL COMMENT '学号',
  `campus_id` bigint NOT NULL COMMENT '校区ID',
  `id_card_no` varchar(64) DEFAULT NULL COMMENT '加密身份证号',
  `avatar_img` varchar(255) DEFAULT NULL COMMENT '本人照片',
  `student_card_img` varchar(255) DEFAULT NULL COMMENT '学生证图片',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待审核 1通过 2驳回',
  `reject_reason` varchar(255) DEFAULT NULL COMMENT '驳回原因',
  `audit_admin_id` bigint DEFAULT NULL COMMENT '审核管理员ID',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_campus_id` (`campus_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿员申请表';

CREATE TABLE `usr_runner_profile` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `runner_no` varchar(50) NOT NULL COMMENT '跑腿员编号',
  `campus_id` bigint NOT NULL COMMENT '校区ID',
  `service_status` tinyint NOT NULL DEFAULT 1 COMMENT '接单状态：1可接单 0暂停接单',
  `auth_status` tinyint NOT NULL DEFAULT 1 COMMENT '认证状态',
  `credit_score` int NOT NULL DEFAULT 100 COMMENT '信用分',
  `total_order_count` int NOT NULL DEFAULT 0 COMMENT '总完成单量',
  `total_income` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计收益',
  `good_rating_rate` decimal(5,2) NOT NULL DEFAULT 100.00 COMMENT '好评率',
  `avg_rating` decimal(3,2) NOT NULL DEFAULT 5.00 COMMENT '平均评分',
  `max_processing_count` int NOT NULL DEFAULT 3 COMMENT '最大同时进行中订单数',
  `last_active_time` datetime DEFAULT NULL COMMENT '最后活跃时间',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  UNIQUE KEY `uk_runner_no` (`runner_no`),
  KEY `idx_campus_id` (`campus_id`),
  KEY `idx_service_status` (`service_status`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿员档案表';

CREATE TABLE `usr_runner_account` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `runner_id` bigint NOT NULL COMMENT '跑腿员ID',
  `available_balance` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '可提现余额',
  `frozen_balance` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '冻结余额',
  `total_income` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计收入',
  `total_withdraw` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计提现',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_runner_id` (`runner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿员账户表';

CREATE TABLE `usr_runner_income` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `runner_id` bigint NOT NULL COMMENT '跑腿员ID',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `income_type` varchar(30) NOT NULL COMMENT '收益类型：收益/补贴/扣罚',
  `amount` decimal(10,2) NOT NULL COMMENT '变动金额',
  `balance_before` decimal(10,2) NOT NULL COMMENT '变动前余额',
  `balance_after` decimal(10,2) NOT NULL COMMENT '变动后余额',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_runner_id` (`runner_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿员收益明细表';

CREATE TABLE `usr_runner_withdraw` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `runner_id` bigint NOT NULL COMMENT '跑腿员ID',
  `withdraw_no` varchar(50) NOT NULL COMMENT '提现单号',
  `amount` decimal(10,2) NOT NULL COMMENT '提现金额',
  `service_fee` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '手续费',
  `real_amount` decimal(10,2) NOT NULL COMMENT '实际到账金额',
  `account_type` varchar(20) NOT NULL COMMENT '收款方式：微信/银行卡',
  `account_name` varchar(50) DEFAULT NULL COMMENT '收款人',
  `account_no` varchar(100) DEFAULT NULL COMMENT '收款账号',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待审核 1通过 2驳回 3已打款',
  `reject_reason` varchar(255) DEFAULT NULL COMMENT '驳回原因',
  `audit_admin_id` bigint DEFAULT NULL COMMENT '审核管理员ID',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `transfer_time` datetime DEFAULT NULL COMMENT '打款时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_withdraw_no` (`withdraw_no`),
  KEY `idx_runner_id` (`runner_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='跑腿员提现申请表';

-- ----------------------------
-- 订单交易表
-- ----------------------------
CREATE TABLE `ord_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(50) NOT NULL COMMENT '订单号',
  `user_id` bigint NOT NULL COMMENT '下单用户ID',
  `runner_id` bigint DEFAULT NULL COMMENT '跑腿员ID',
  `campus_id` bigint NOT NULL COMMENT '校区ID',
  `service_type_id` bigint NOT NULL COMMENT '服务类型ID',
  `biz_type` varchar(30) NOT NULL COMMENT '业务类型：express/takeout/buy/delivery/custom',
  `order_status` varchar(30) NOT NULL COMMENT '订单状态',
  `pay_status` tinyint NOT NULL DEFAULT 0 COMMENT '支付状态：0未支付 1已支付 2已退款',
  `dispatch_mode` varchar(20) NOT NULL DEFAULT 'grab' COMMENT '派单模式：grab抢单 assign派单',
  `pickup_building_id` bigint DEFAULT NULL COMMENT '取货地点ID',
  `pickup_address` varchar(255) NOT NULL COMMENT '取货地址',
  `pickup_contact_name` varchar(50) DEFAULT NULL COMMENT '取货联系人',
  `pickup_contact_phone` varchar(20) DEFAULT NULL COMMENT '取货联系电话',
  `delivery_building_id` bigint DEFAULT NULL COMMENT '送达地点ID',
  `delivery_address` varchar(255) NOT NULL COMMENT '送达地址',
  `delivery_contact_name` varchar(50) NOT NULL COMMENT '收货联系人',
  `delivery_contact_phone` varchar(20) NOT NULL COMMENT '收货联系电话',
  `expect_time` datetime DEFAULT NULL COMMENT '期望送达时间',
  `is_urgent` tinyint NOT NULL DEFAULT 0 COMMENT '是否加急：1是 0否',
  `remark` varchar(500) DEFAULT NULL COMMENT '订单备注',
  `goods_count` int NOT NULL DEFAULT 1 COMMENT '件数',
  `goods_weight` decimal(10,2) DEFAULT NULL COMMENT '重量',
  `goods_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '商品金额',
  `base_fee` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '基础费用',
  `extra_fee` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '附加费用',
  `discount_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠金额',
  `pay_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '实付金额',
  `runner_income_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '跑腿员收益',
  `platform_commission_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '平台抽成',
  `accept_time` datetime DEFAULT NULL COMMENT '接单时间',
  `pickup_time` datetime DEFAULT NULL COMMENT '取货时间',
  `delivery_time` datetime DEFAULT NULL COMMENT '送达时间',
  `finish_time` datetime DEFAULT NULL COMMENT '完成时间',
  `cancel_time` datetime DEFAULT NULL COMMENT '取消时间',
  `cancel_type` varchar(20) DEFAULT NULL COMMENT '取消类型：用户/跑腿员/平台',
  `cancel_reason` varchar(255) DEFAULT NULL COMMENT '取消原因',
  `auto_confirm_time` datetime DEFAULT NULL COMMENT '自动确认时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_runner_id` (`runner_id`),
  KEY `idx_campus_id` (`campus_id`),
  KEY `idx_service_type_id` (`service_type_id`),
  KEY `idx_order_status` (`order_status`),
  KEY `idx_pay_status` (`pay_status`),
  KEY `idx_created_time` (`created_time`),
  KEY `idx_runner_status` (`runner_id`, `order_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单主表';

CREATE TABLE `ord_order_express` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `courier_company` varchar(50) DEFAULT NULL COMMENT '快递公司',
  `station_name` varchar(100) NOT NULL COMMENT '驿站/快递柜名称',
  `pickup_code` varchar(100) NOT NULL COMMENT '取件码',
  `package_count` int NOT NULL DEFAULT 1 COMMENT '包裹数量',
  `package_size` varchar(30) DEFAULT NULL COMMENT '包裹大小',
  `is_paid_advance` tinyint NOT NULL DEFAULT 0 COMMENT '是否代垫：1是 0否',
  `advance_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '代垫金额',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='快递代取扩展表';

CREATE TABLE `ord_order_takeout` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `merchant_name` varchar(100) NOT NULL COMMENT '商家名称',
  `pickup_point` varchar(100) NOT NULL COMMENT '取餐点',
  `meal_code` varchar(100) DEFAULT NULL COMMENT '取餐码',
  `estimated_ready_time` datetime DEFAULT NULL COMMENT '预计出餐时间',
  `is_paid` tinyint NOT NULL DEFAULT 1 COMMENT '是否已支付：1是 0否',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外卖代拿扩展表';

CREATE TABLE `ord_order_buy` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `goods_list_text` text NOT NULL COMMENT '商品清单',
  `budget_amount` decimal(10,2) NOT NULL COMMENT '预算金额',
  `purchase_place` varchar(100) DEFAULT NULL COMMENT '购买地点',
  `allow_substitute` tinyint NOT NULL DEFAULT 0 COMMENT '是否接受替代商品：1是 0否',
  `receipt_img` varchar(255) DEFAULT NULL COMMENT '小票凭证图片',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='校园代买扩展表';

CREATE TABLE `ord_order_delivery` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `goods_name` varchar(100) NOT NULL COMMENT '物品名称',
  `goods_type` varchar(50) DEFAULT NULL COMMENT '物品类型',
  `is_fragile` tinyint NOT NULL DEFAULT 0 COMMENT '是否易碎：1是 0否',
  `estimated_weight` decimal(10,2) DEFAULT NULL COMMENT '预估重量',
  `handover_mode` varchar(30) DEFAULT NULL COMMENT '交接方式',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物品代送扩展表';

CREATE TABLE `ord_order_custom` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `custom_desc` text NOT NULL COMMENT '自定义需求描述',
  `budget_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '预算金额',
  `expected_finish_time` datetime DEFAULT NULL COMMENT '期望完成时间',
  `audit_status` tinyint NOT NULL DEFAULT 0 COMMENT '审核状态：0待审核 1通过 2驳回',
  `reject_reason` varchar(255) DEFAULT NULL COMMENT '驳回原因',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_id` (`order_id`),
  KEY `idx_audit_status` (`audit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='自定义跑腿扩展表';

CREATE TABLE `ord_order_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `from_status` varchar(30) DEFAULT NULL COMMENT '原状态',
  `to_status` varchar(30) NOT NULL COMMENT '新状态',
  `oper_role` varchar(20) NOT NULL COMMENT '操作角色：user/runner/admin/system',
  `oper_user_id` bigint DEFAULT NULL COMMENT '操作人ID',
  `oper_user_name` varchar(50) DEFAULT NULL COMMENT '操作人名称',
  `remark` varchar(255) DEFAULT NULL COMMENT '操作说明',
  `proof_img` varchar(255) DEFAULT NULL COMMENT '凭证图片',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单状态流转表';

CREATE TABLE `ord_order_assign` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `assign_type` varchar(20) NOT NULL COMMENT '派单类型：系统派单/人工派单/抢单',
  `runner_id` bigint NOT NULL COMMENT '跑腿员ID',
  `assign_admin_id` bigint DEFAULT NULL COMMENT '派单管理员ID',
  `assign_status` tinyint NOT NULL DEFAULT 1 COMMENT '派单结果：1成功 0失败',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_runner_id` (`runner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单派单记录表';

-- ----------------------------
-- 支付与结算表
-- ----------------------------
CREATE TABLE `pay_payment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `order_no` varchar(50) NOT NULL COMMENT '订单号',
  `pay_no` varchar(50) NOT NULL COMMENT '支付单号',
  `pay_channel` varchar(20) NOT NULL COMMENT '支付渠道：wechat/balance',
  `transaction_no` varchar(100) DEFAULT NULL COMMENT '第三方流水号',
  `pay_amount` decimal(10,2) NOT NULL COMMENT '支付金额',
  `pay_status` tinyint NOT NULL DEFAULT 0 COMMENT '支付状态：0待支付 1成功 2失败',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `notify_time` datetime DEFAULT NULL COMMENT '回调时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pay_no` (`pay_no`),
  UNIQUE KEY `uk_transaction_no` (`transaction_no`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_order_no` (`order_no`),
  KEY `idx_pay_status` (`pay_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付记录表';

CREATE TABLE `pay_refund` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `refund_no` varchar(50) NOT NULL COMMENT '退款单号',
  `payment_id` bigint NOT NULL COMMENT '支付记录ID',
  `refund_amount` decimal(10,2) NOT NULL COMMENT '退款金额',
  `refund_reason` varchar(255) DEFAULT NULL COMMENT '退款原因',
  `refund_status` tinyint NOT NULL DEFAULT 0 COMMENT '退款状态：0处理中 1成功 2失败',
  `refund_channel` varchar(20) NOT NULL COMMENT '退款渠道',
  `transaction_refund_no` varchar(100) DEFAULT NULL COMMENT '第三方退款号',
  `apply_user_role` varchar(20) DEFAULT NULL COMMENT '发起角色',
  `audit_admin_id` bigint DEFAULT NULL COMMENT '审核管理员ID',
  `refund_time` datetime DEFAULT NULL COMMENT '退款时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_no` (`refund_no`),
  UNIQUE KEY `uk_transaction_refund_no` (`transaction_refund_no`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_payment_id` (`payment_id`),
  KEY `idx_refund_status` (`refund_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='退款记录表';

-- ----------------------------
-- 售后与评价表
-- ----------------------------
CREATE TABLE `afs_complaint` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `complaint_no` varchar(50) NOT NULL COMMENT '售后单号',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `user_id` bigint NOT NULL COMMENT '投诉用户ID',
  `runner_id` bigint DEFAULT NULL COMMENT '跑腿员ID',
  `complaint_type` varchar(30) NOT NULL COMMENT '投诉类型：超时/态度/丢件/少件/其他',
  `complaint_content` varchar(1000) NOT NULL COMMENT '投诉内容',
  `complaint_img` varchar(1000) DEFAULT NULL COMMENT '投诉图片JSON或逗号分隔',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待处理 1处理中 2已完成 3已驳回',
  `responsibility_type` varchar(20) DEFAULT NULL COMMENT '责任方：用户/跑腿员/平台/无责',
  `result_desc` varchar(500) DEFAULT NULL COMMENT '处理结果',
  `compensation_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '补偿金额',
  `refund_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '退款金额',
  `handler_admin_id` bigint DEFAULT NULL COMMENT '处理管理员ID',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_complaint_no` (`complaint_no`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_runner_id` (`runner_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='投诉售后表';

CREATE TABLE `afs_complaint_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `complaint_id` bigint NOT NULL COMMENT '售后ID',
  `oper_role` varchar(20) NOT NULL COMMENT '操作角色：user/admin/runner/system',
  `oper_user_id` bigint DEFAULT NULL COMMENT '操作人ID',
  `content` varchar(1000) NOT NULL COMMENT '处理内容',
  `attachment` varchar(500) DEFAULT NULL COMMENT '附件',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_complaint_id` (`complaint_id`),
  KEY `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='售后处理记录表';

CREATE TABLE `afs_comment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `user_id` bigint NOT NULL COMMENT '评价用户ID',
  `runner_id` bigint DEFAULT NULL COMMENT '跑腿员ID',
  `rating_score` tinyint NOT NULL COMMENT '评分：1-5',
  `content` varchar(500) DEFAULT NULL COMMENT '评价内容',
  `img_urls` varchar(1000) DEFAULT NULL COMMENT '图片地址集合',
  `is_anonymous` tinyint NOT NULL DEFAULT 0 COMMENT '是否匿名：1是 0否',
  `is_append` tinyint NOT NULL DEFAULT 0 COMMENT '是否追评：1是 0否',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1正常 0隐藏',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_runner_id` (`runner_id`),
  KEY `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单评价表';

-- ----------------------------
-- 营销运营表
-- ----------------------------
CREATE TABLE `mkt_coupon_template` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `coupon_name` varchar(100) NOT NULL COMMENT '优惠券名称',
  `coupon_type` varchar(20) NOT NULL COMMENT '优惠券类型：满减/折扣/免运费',
  `coupon_desc` varchar(255) DEFAULT NULL COMMENT '优惠券说明',
  `threshold_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '使用门槛',
  `discount_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠金额/面额',
  `discount_rate` decimal(5,2) DEFAULT NULL COMMENT '折扣值，最多 10 折',
  `max_discount_amount` decimal(10,2) DEFAULT NULL COMMENT '折扣券最高减免金额',
  `total_count` int NOT NULL DEFAULT 0 COMMENT '发放总量',
  `received_count` int NOT NULL DEFAULT 0 COMMENT '已领取数量',
  `used_count` int NOT NULL DEFAULT 0 COMMENT '已使用数量',
  `per_user_limit` int NOT NULL DEFAULT 1 COMMENT '每人限领数量',
  `valid_type` varchar(20) NOT NULL COMMENT '有效期类型：固定时间/领券后天数',
  `valid_start_time` datetime DEFAULT NULL COMMENT '生效开始时间',
  `valid_end_time` datetime DEFAULT NULL COMMENT '生效结束时间',
  `valid_days` int DEFAULT NULL COMMENT '领券后有效天数',
  `service_scope_json` json DEFAULT NULL COMMENT '适用服务范围',
  `applicable_range_type` varchar(30) NOT NULL DEFAULT 'ALL' COMMENT '适用范围：ALL/SERVICE/GOODS',
  `applicable_range_json` json DEFAULT NULL COMMENT '适用商品或服务范围明细',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_coupon_name` (`coupon_name`),
  KEY `idx_status` (`status`),
  KEY `idx_valid_end_time` (`valid_end_time`),
  KEY `idx_deleted_status` (`deleted`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券模板表';

CREATE TABLE `mkt_user_coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `coupon_template_id` bigint NOT NULL COMMENT '优惠券模板ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `coupon_code` varchar(50) NOT NULL COMMENT '券码',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0未使用 1已使用 2已过期',
  `receive_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
  `use_time` datetime DEFAULT NULL COMMENT '使用时间',
  `expire_time` datetime NOT NULL COMMENT '过期时间',
  `order_id` bigint DEFAULT NULL COMMENT '使用订单ID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_coupon_code` (`coupon_code`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_coupon_template_id` (`coupon_template_id`),
  KEY `idx_status` (`status`),
  KEY `idx_expire_time` (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户优惠券表';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券发放日志表';

CREATE TABLE `mkt_banner` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(100) NOT NULL COMMENT '标题',
  `image_url` varchar(255) NOT NULL COMMENT '图片地址',
  `link_type` varchar(20) NOT NULL COMMENT '跳转类型：页面/活动/外链',
  `link_value` varchar(255) DEFAULT NULL COMMENT '跳转值',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_sort_no` (`sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='轮播图表';

CREATE TABLE `mkt_notice` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(100) NOT NULL COMMENT '标题',
  `content` text NOT NULL COMMENT '内容',
  `notice_type` varchar(20) NOT NULL COMMENT '公告类型：系统/活动/通知',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `publish_time` datetime DEFAULT NULL COMMENT '发布时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_publish_time` (`publish_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告表';

-- ----------------------------
-- 公共支撑表
-- ----------------------------
CREATE TABLE `sys_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receiver_user_id` bigint NOT NULL COMMENT '接收用户ID',
  `receiver_role` varchar(20) NOT NULL COMMENT '接收角色：student/runner/admin',
  `message_type` varchar(30) NOT NULL COMMENT '消息类型：订单/支付/售后/公告',
  `title` varchar(100) NOT NULL COMMENT '标题',
  `content` varchar(500) NOT NULL COMMENT '内容',
  `biz_id` bigint DEFAULT NULL COMMENT '关联业务ID',
  `biz_type` varchar(30) DEFAULT NULL COMMENT '关联业务类型',
  `read_status` tinyint NOT NULL DEFAULT 0 COMMENT '是否已读：0未读 1已读',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_receiver_user_id` (`receiver_user_id`),
  KEY `idx_read_status` (`read_status`),
  KEY `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内消息表';

CREATE TABLE `sys_file` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `biz_type` varchar(30) DEFAULT NULL COMMENT '业务类型',
  `biz_id` bigint DEFAULT NULL COMMENT '业务ID',
  `file_name` varchar(255) NOT NULL COMMENT '文件名',
  `file_url` varchar(255) NOT NULL COMMENT '文件地址',
  `file_type` varchar(30) DEFAULT NULL COMMENT '文件类型',
  `file_size` bigint DEFAULT NULL COMMENT '文件大小',
  `uploader_id` bigint DEFAULT NULL COMMENT '上传人ID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_biz` (`biz_type`, `biz_id`),
  KEY `idx_uploader_id` (`uploader_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文件附件表';

-- ----------------------------
-- 初始化基础数据
-- ----------------------------
INSERT INTO `base_service_type`
(`service_code`, `service_name`, `icon_url`, `description`, `sort_no`, `status`, `created_time`, `updated_time`, `deleted`)
VALUES
('EXPRESS', '快递代取', NULL, '从校园驿站或快递柜代取快递', 1, 1, NOW(), NOW(), 0),
('TAKEOUT', '外卖代拿', NULL, '从取餐点代拿外卖并配送', 2, 1, NOW(), NOW(), 0),
('BUY', '校园代买', NULL, '代买零食、日用品、文具等', 3, 1, NOW(), NOW(), 0),
('DELIVERY', '物品代送', NULL, '校园内物品同城代送', 4, 1, NOW(), NOW(), 0),
('CUSTOM', '自定义跑腿', NULL, '自定义个性化跑腿需求', 5, 1, NOW(), NOW(), 0);

INSERT INTO `sys_role`
(`role_code`, `role_name`, `status`, `remark`, `created_time`, `updated_time`, `deleted`)
VALUES
('SUPER_ADMIN', '超级管理员', 1, '系统最高权限角色', NOW(), NOW(), 0),
('OPERATOR', '运营管理员', 1, '负责用户、订单、活动运营', NOW(), NOW(), 0),
('FINANCE', '财务管理员', 1, '负责支付、退款、提现审核', NOW(), NOW(), 0),
('AUDITOR', '审核管理员', 1, '负责跑腿员审核与售后审核', NOW(), NOW(), 0);

SET FOREIGN_KEY_CHECKS = 1;
