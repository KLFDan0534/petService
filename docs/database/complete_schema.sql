-- =============================================================================
-- pet_service 数据库完整结构（项目唯一权威 SQL 文件）
-- 生成时间：2026-11-09
--
-- 事实来源：本地 Docker 容器 pet-mysql（mysql 8.0.46）中 pet_service 库的
--           SHOW CREATE TABLE / mysqldump --no-data 只读导出结果。
-- 字符集：utf8mb4    排序规则：utf8mb4_0900_ai_ci    引擎：InnoDB
-- 对象：50 张表 / 0 个外键；无视图、触发器、存储过程、函数、事件。
--
-- 与实库的两处有意差异（均经确认）：
-- 1. 合并了 docs/2026-11-09-night-pricing-checkout-migration.sql 的 6 个新增列
--    （pet_order_wsh 5 列 + payment_wsh 1 列），实库尚未应用该迁移；
-- 2. 实库中 303 条中文注释为双编码乱码，此处已按可逆规则还原为原始中文。
--    除上述两点外，表、列、类型、长度、NULL、默认值、主键、索引、外键、
--    引擎、字符集、排序规则与实库完全一致。
--
-- 说明：
-- 1. 仅含结构，不含任何业务数据；每张表只有一份 CREATE TABLE 定义。
-- 2. 可在全新空库中直接执行；AUTO_INCREMENT 起始值已移除。
-- 3. 外键依赖已按顺序排列，并用 FOREIGN_KEY_CHECKS=0 包裹。
-- =============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS `pet_service`
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `pet_service`;

-- ---------------------------------------------------------------------------
-- Table: address_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `address_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL COMMENT '用户ID',
  `label_wsh` varchar(50) DEFAULT '' COMMENT '标签(家/公司/学校)',
  `name_wsh` varchar(50) NOT NULL COMMENT '收货人姓名',
  `phone_wsh` varchar(20) NOT NULL COMMENT '收货人电话',
  `address_wsh` varchar(500) NOT NULL COMMENT '详细地址',
  `detail_wsh` varchar(500) DEFAULT '' COMMENT '门牌号等补充信息',
  `latitude_wsh` decimal(10,7) DEFAULT NULL COMMENT '纬度',
  `longitude_wsh` decimal(10,7) DEFAULT NULL COMMENT '经度',
  `is_default_wsh` tinyint DEFAULT '0' COMMENT '是否默认 0-否 1-是',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收货地址';

-- ---------------------------------------------------------------------------
-- Table: ai_chat_history_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `ai_chat_history_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL,
  `session_id_wsh` varchar(64) NOT NULL,
  `role_wsh` varchar(20) NOT NULL,
  `content_wsh` text NOT NULL,
  `sources_wsh` varchar(500) DEFAULT NULL,
  `need_human_wsh` tinyint DEFAULT '0',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_ai_chat_user` (`user_id_wsh`),
  KEY `idx_ai_chat_session` (`session_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI聊天历史表';

-- ---------------------------------------------------------------------------
-- Table: ai_report_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `ai_report_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_id_wsh` bigint NOT NULL,
  `pet_id_wsh` bigint NOT NULL,
  `keeper_id_wsh` bigint NOT NULL,
  `content_wsh` text,
  `type_wsh` varchar(50) DEFAULT NULL COMMENT 'daily/final/health',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: business_hours_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `business_hours_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `merchant_id_wsh` bigint NOT NULL COMMENT '商家ID',
  `day_of_week_wsh` tinyint NOT NULL COMMENT '星期(1-7)',
  `open_time_wsh` time NOT NULL COMMENT '营业开始时间',
  `close_time_wsh` time NOT NULL COMMENT '营业结束时间',
  `is_closed_wsh` tinyint DEFAULT '0' COMMENT '是否休息 1=休',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_merchant_day` (`merchant_id_wsh`,`day_of_week_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='营业时间表';

-- ---------------------------------------------------------------------------
-- Table: care_record_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `care_record_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_id_wsh` bigint NOT NULL COMMENT '订单ID',
  `pet_id_wsh` bigint DEFAULT NULL COMMENT '宠物ID',
  `keeper_id_wsh` bigint DEFAULT NULL COMMENT '寄养员ID',
  `type_wsh` varchar(20) DEFAULT 'feed' COMMENT '类型: feed-喂食 activity-活动 medication-用药 health-健康',
  `content_wsh` text COMMENT '记录内容',
  `images_wsh` varchar(2000) DEFAULT NULL COMMENT '图片URL(逗号分隔)',
  `record_time_wsh` datetime DEFAULT NULL COMMENT '记录时间',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='寄养过程记录';

-- ---------------------------------------------------------------------------
-- Table: category_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `category_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `name_wsh` varchar(50) NOT NULL COMMENT '分类名称',
  `parent_id_wsh` bigint DEFAULT '0' COMMENT '父分类ID,0表示一级分类',
  `sort_order_wsh` int DEFAULT '0' COMMENT '排序',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: chat_message_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `chat_message_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `from_user_id_wsh` bigint NOT NULL,
  `to_user_id_wsh` bigint NOT NULL,
  `order_id_wsh` bigint DEFAULT NULL,
  `content_wsh` text,
  `type_wsh` varchar(20) DEFAULT 'text' COMMENT 'text/image/video/file',
  `file_url_wsh` varchar(500) DEFAULT NULL,
  `read_wsh` tinyint DEFAULT '0',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_chat_order_created` (`order_id_wsh`,`created_at_wsh`),
  KEY `idx_chat_order_id` (`order_id_wsh`,`id_wsh`),
  KEY `idx_chat_to_read` (`to_user_id_wsh`,`read_wsh`),
  KEY `idx_chat_order_pair` (`order_id_wsh`,`from_user_id_wsh`,`to_user_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: complaint_message_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `complaint_message_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `complaint_id_wsh` bigint NOT NULL COMMENT '投诉ID',
  `from_user_id_wsh` bigint DEFAULT NULL COMMENT '发送人ID',
  `to_user_id_wsh` bigint DEFAULT NULL COMMENT '接收人ID',
  `content_wsh` text NOT NULL COMMENT '消息内容',
  `file_url_wsh` varchar(500) DEFAULT NULL COMMENT '图片附件URL',
  `is_read_wsh` tinyint DEFAULT '0' COMMENT '是否已读',
  `deleted_wsh` tinyint DEFAULT '0' COMMENT '逻辑删除',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id_wsh`),
  KEY `idx_complaint_id` (`complaint_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='投诉沟通消息表';

-- ---------------------------------------------------------------------------
-- Table: complaint_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `complaint_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_id_wsh` bigint DEFAULT NULL,
  `merchant_id_wsh` bigint DEFAULT NULL,
  `owner_id_wsh` bigint NOT NULL,
  `target_id_wsh` bigint DEFAULT NULL,
  `target_type_wsh` varchar(20) DEFAULT NULL COMMENT 'merchant/keeper',
  `title_wsh` varchar(200) DEFAULT NULL,
  `content_wsh` text,
  `images_wsh` text,
  `status_wsh` varchar(20) DEFAULT 'pending' COMMENT 'pending/processing/resolved/rejected',
  `result_wsh` text,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: content_review_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `content_review_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `target_type_wsh` varchar(50) NOT NULL COMMENT '目标类型: rating/complaint/chat/等',
  `target_id_wsh` bigint NOT NULL COMMENT '目标ID',
  `reporter_id_wsh` bigint DEFAULT NULL COMMENT '举报人',
  `reason_wsh` varchar(500) DEFAULT NULL COMMENT '举报原因',
  `status_wsh` varchar(20) DEFAULT 'pending' COMMENT '状态: pending-待审核 approved-已通过 rejected-已驳回',
  `reviewer_id_wsh` bigint DEFAULT NULL COMMENT '审核人',
  `review_remark_wsh` varchar(500) DEFAULT NULL COMMENT '审核备注',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容审核';

-- ---------------------------------------------------------------------------
-- Table: coupon_template_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `coupon_template_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `name_wsh` varchar(100) NOT NULL,
  `type_wsh` varchar(20) NOT NULL,
  `threshold_amount_wsh` decimal(10,2) DEFAULT '0.00',
  `discount_amount_wsh` decimal(10,2) DEFAULT '0.00',
  `discount_rate_wsh` decimal(5,2) DEFAULT NULL,
  `max_discount_amount_wsh` decimal(10,2) DEFAULT NULL,
  `total_quantity_wsh` int DEFAULT NULL,
  `issued_quantity_wsh` int DEFAULT '0',
  `per_user_limit_wsh` int DEFAULT '1',
  `valid_from_wsh` datetime NOT NULL,
  `valid_to_wsh` datetime NOT NULL,
  `status_wsh` tinyint DEFAULT '1',
  `scope_type_wsh` varchar(20) DEFAULT 'platform',
  `merchant_id_wsh` bigint DEFAULT NULL,
  `created_by_wsh` bigint DEFAULT NULL,
  `remark_wsh` varchar(500) DEFAULT NULL,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_coupon_template_status` (`status_wsh`,`valid_from_wsh`,`valid_to_wsh`),
  KEY `idx_coupon_template_scope` (`scope_type_wsh`,`merchant_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='优惠券模板';

-- ---------------------------------------------------------------------------
-- Table: coupon_usage_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `coupon_usage_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_coupon_id_wsh` bigint NOT NULL,
  `template_id_wsh` bigint NOT NULL,
  `user_id_wsh` bigint NOT NULL,
  `order_id_wsh` bigint NOT NULL,
  `order_no_wsh` varchar(50) NOT NULL,
  `discount_amount_wsh` decimal(10,2) NOT NULL,
  `funding_party_wsh` varchar(20) DEFAULT 'platform',
  `status_wsh` varchar(20) DEFAULT 'used',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_coupon_usage_user_coupon` (`user_coupon_id_wsh`),
  KEY `idx_coupon_usage_order` (`order_id_wsh`),
  KEY `idx_coupon_usage_user` (`user_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='优惠券核销记录';

-- ---------------------------------------------------------------------------
-- Table: favorite_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `favorite_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL,
  `target_id_wsh` bigint NOT NULL,
  `target_type_wsh` varchar(20) NOT NULL COMMENT 'merchant/keeper/service',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_user_target` (`user_id_wsh`,`target_id_wsh`,`target_type_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: file_record_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `file_record_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `original_name_wsh` varchar(255) DEFAULT NULL COMMENT '原始文件名',
  `object_name_wsh` varchar(500) NOT NULL COMMENT 'MinIO对象名',
  `size_wsh` bigint DEFAULT NULL COMMENT '文件大小',
  `content_type_wsh` varchar(100) DEFAULT NULL COMMENT '文件类型',
  `purpose_wsh` varchar(50) DEFAULT NULL COMMENT '文件用途: product-产品图片 avatar-头像 evidence-资质证明 其他',
  `merchant_id_wsh` bigint DEFAULT NULL COMMENT '服务端归属商家ID(产品图片等受管文件)',
  `user_id_wsh` bigint DEFAULT NULL COMMENT '上传用户ID',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_file_record_user` (`user_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件上传记录表';

-- ---------------------------------------------------------------------------
-- Table: keeper_attendance_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `keeper_attendance_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `keeper_id_wsh` bigint NOT NULL,
  `merchant_id_wsh` bigint NOT NULL,
  `check_in_at_wsh` datetime NOT NULL,
  `check_in_latitude_wsh` decimal(10,7) NOT NULL,
  `check_in_longitude_wsh` decimal(10,7) NOT NULL,
  `check_in_address_wsh` varchar(500) DEFAULT NULL,
  `check_in_accuracy_wsh` decimal(10,2) DEFAULT NULL,
  `check_in_distance_wsh` decimal(10,2) NOT NULL,
  `check_out_at_wsh` datetime DEFAULT NULL,
  `check_out_latitude_wsh` decimal(10,7) DEFAULT NULL,
  `check_out_longitude_wsh` decimal(10,7) DEFAULT NULL,
  `check_out_address_wsh` varchar(500) DEFAULT NULL,
  `check_out_accuracy_wsh` decimal(10,2) DEFAULT NULL,
  `check_out_distance_wsh` decimal(10,2) DEFAULT NULL,
  `radius_meters_wsh` int NOT NULL,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_keeper_day` (`keeper_id_wsh`,`check_in_at_wsh`),
  KEY `idx_merchant_day` (`merchant_id_wsh`,`check_in_at_wsh`),
  KEY `idx_open_shift` (`keeper_id_wsh`,`check_out_at_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='keeper attendance';

-- ---------------------------------------------------------------------------
-- Table: keeper_leave_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `keeper_leave_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `keeper_id_wsh` bigint NOT NULL,
  `merchant_id_wsh` bigint NOT NULL,
  `start_date_wsh` date NOT NULL,
  `end_date_wsh` date NOT NULL,
  `reason_wsh` varchar(500) DEFAULT NULL,
  `status_wsh` varchar(20) NOT NULL DEFAULT 'pending' COMMENT '审批状态 pending/approved/rejected',
  `created_by_wsh` bigint DEFAULT NULL,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_keeper_range` (`keeper_id_wsh`,`start_date_wsh`,`end_date_wsh`),
  KEY `idx_merchant_range` (`merchant_id_wsh`,`start_date_wsh`,`end_date_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='keeper leave';

-- ---------------------------------------------------------------------------
-- Table: keeper_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `keeper_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `merchant_id_wsh` bigint NOT NULL,
  `user_id_wsh` bigint NOT NULL,
  `name_wsh` varchar(50) NOT NULL,
  `phone_wsh` varchar(20) DEFAULT NULL,
  `avatar_wsh` varchar(500) DEFAULT NULL,
  `experience_years_wsh` int DEFAULT '0',
  `rating_wsh` decimal(3,2) DEFAULT '5.00',
  `completion_rate_wsh` decimal(5,2) DEFAULT '100.00',
  `complaint_rate_wsh` decimal(5,2) DEFAULT '0.00',
  `price_per_day_wsh` decimal(10,2) NOT NULL,
  `max_pets_wsh` int DEFAULT '5',
  `current_pets_wsh` int DEFAULT '0',
  `status_wsh` tinyint DEFAULT '1' COMMENT '0-offline 1-online',
  `offline_source_wsh` tinyint DEFAULT '0' COMMENT 'offline source: 0-store/system 1-keeper manual',
  `bio_wsh` text COMMENT '简介',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: member_plan_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `member_plan_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `code_wsh` varchar(50) NOT NULL COMMENT '套餐编码',
  `name_wsh` varchar(100) NOT NULL COMMENT '套餐名称',
  `level_wsh` int NOT NULL DEFAULT '1' COMMENT '会员等级',
  `price_wsh` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '套餐价格',
  `duration_days_wsh` int NOT NULL COMMENT '有效天数',
  `discount_rate_wsh` decimal(5,2) DEFAULT '1.00' COMMENT '订单折扣率',
  `coupon_template_id_wsh` bigint NOT NULL COMMENT '会员赠送优惠券模板',
  `coupon_count_wsh` tinyint NOT NULL DEFAULT '1' COMMENT '会员赠送优惠券数量',
  `monthly_coupon_config_wsh` text COMMENT '月度券包配置JSON',
  `benefit_config_wsh` text COMMENT '权益配置JSON',
  `status_wsh` tinyint DEFAULT '1' COMMENT '0-禁用 1-启用',
  `sort_order_wsh` int DEFAULT '0' COMMENT '排序',
  `remark_wsh` varchar(500) DEFAULT NULL COMMENT '备注',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_member_plan_code` (`code_wsh`),
  KEY `idx_member_plan_status` (`status_wsh`,`level_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员套餐';

-- ---------------------------------------------------------------------------
-- Table: membership_benefit_usage_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `membership_benefit_usage_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL COMMENT '用户ID',
  `membership_id_wsh` bigint DEFAULT NULL COMMENT '用户会员ID',
  `plan_id_wsh` bigint DEFAULT NULL COMMENT '套餐ID',
  `benefit_type_wsh` varchar(30) NOT NULL COMMENT 'discount/coupon/free_service等',
  `benefit_code_wsh` varchar(50) DEFAULT NULL COMMENT '权益编码',
  `business_type_wsh` varchar(50) DEFAULT NULL COMMENT '业务类型',
  `business_id_wsh` varchar(100) DEFAULT NULL COMMENT '业务ID',
  `amount_wsh` decimal(10,2) DEFAULT '0.00' COMMENT '权益金额',
  `quantity_wsh` int DEFAULT '1' COMMENT '使用数量',
  `usage_status_wsh` varchar(20) DEFAULT 'used' COMMENT 'locked/used/released',
  `request_id_wsh` varchar(120) DEFAULT NULL COMMENT '幂等请求ID',
  `usage_snapshot_wsh` text COMMENT '使用快照JSON',
  `used_at_wsh` datetime DEFAULT NULL COMMENT '使用时间',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_membership_usage_request` (`request_id_wsh`),
  KEY `idx_membership_usage_user_type` (`user_id_wsh`,`benefit_type_wsh`),
  KEY `idx_membership_usage_business` (`business_type_wsh`,`business_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员权益使用记录';

-- ---------------------------------------------------------------------------
-- Table: membership_event_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `membership_event_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL COMMENT '用户ID',
  `membership_id_wsh` bigint DEFAULT NULL COMMENT '用户会员ID',
  `membership_order_id_wsh` bigint DEFAULT NULL COMMENT '会员订单ID',
  `event_type_wsh` varchar(50) NOT NULL COMMENT '事件类型',
  `event_status_wsh` varchar(20) DEFAULT 'success' COMMENT '事件状态',
  `operator_id_wsh` bigint DEFAULT NULL COMMENT '操作人',
  `message_wsh` varchar(500) DEFAULT NULL COMMENT '事件说明',
  `event_snapshot_wsh` text COMMENT '事件快照JSON',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_membership_event_user` (`user_id_wsh`,`created_at_wsh`),
  KEY `idx_membership_event_membership` (`membership_id_wsh`),
  KEY `idx_membership_event_order` (`membership_order_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员生命周期事件';

-- ---------------------------------------------------------------------------
-- Table: membership_order_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `membership_order_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_no_wsh` varchar(50) NOT NULL COMMENT '会员订单号',
  `user_id_wsh` bigint NOT NULL COMMENT '用户ID',
  `plan_id_wsh` bigint NOT NULL COMMENT '套餐ID',
  `plan_code_wsh` varchar(50) DEFAULT NULL COMMENT '套餐编码',
  `amount_wsh` decimal(10,2) NOT NULL COMMENT '支付金额',
  `pay_method_wsh` varchar(20) DEFAULT 'balance' COMMENT '支付方式',
  `status_wsh` varchar(20) DEFAULT 'pending' COMMENT 'pending/paid/cancelled/refunded',
  `paid_at_wsh` datetime DEFAULT NULL COMMENT '支付时间',
  `membership_start_at_wsh` datetime DEFAULT NULL COMMENT '本次生效时间',
  `membership_end_at_wsh` datetime DEFAULT NULL COMMENT '本次到期时间',
  `request_id_wsh` varchar(120) DEFAULT NULL COMMENT '幂等请求ID',
  `plan_snapshot_wsh` text COMMENT '下单套餐快照JSON',
  `remark_wsh` varchar(500) DEFAULT NULL COMMENT '备注',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_membership_order_no` (`order_no_wsh`),
  UNIQUE KEY `uk_membership_order_request` (`request_id_wsh`),
  KEY `idx_membership_order_user_status` (`user_id_wsh`,`status_wsh`),
  KEY `idx_membership_order_plan` (`plan_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员购买与续费订单';

-- ---------------------------------------------------------------------------
-- Table: merchant_customer_service_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `merchant_customer_service_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `merchant_id_wsh` bigint NOT NULL COMMENT 'Merchant ID',
  `user_id_wsh` bigint NOT NULL COMMENT 'Applicant/customer service user ID',
  `applicant_note_wsh` varchar(500) DEFAULT NULL COMMENT 'Application note',
  `review_note_wsh` varchar(500) DEFAULT NULL COMMENT 'Merchant review note',
  `status_wsh` varchar(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/approved/rejected',
  `reviewer_id_wsh` bigint DEFAULT NULL COMMENT 'Merchant reviewer user ID',
  `reviewed_at_wsh` datetime DEFAULT NULL COMMENT 'Review time',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_mcs_merchant_user` (`merchant_id_wsh`,`user_id_wsh`),
  KEY `idx_mcs_user_status` (`user_id_wsh`,`status_wsh`),
  KEY `idx_mcs_merchant_status` (`merchant_id_wsh`,`status_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Merchant customer service applications';

-- ---------------------------------------------------------------------------
-- Table: merchant_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `merchant_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL,
  `name_wsh` varchar(100) NOT NULL,
  `phone_wsh` varchar(20) DEFAULT NULL,
  `address_wsh` varchar(255) DEFAULT NULL,
  `latitude_wsh` decimal(10,6) DEFAULT NULL,
  `longitude_wsh` decimal(10,6) DEFAULT NULL,
  `description_wsh` text,
  `business_license_wsh` varchar(500) DEFAULT NULL,
  `rating_wsh` decimal(3,2) DEFAULT '5.00',
  `status_wsh` tinyint DEFAULT '0' COMMENT '0-pending 1-approved 2-rejected',
  `store_mode_wsh` tinyint DEFAULT '0' COMMENT '0-auto 1-manual-open 2-manual-close',
  `store_status_wsh` tinyint DEFAULT '0' COMMENT '0-closed 1-open',
  `future_booking_enabled_wsh` tinyint NOT NULL DEFAULT '1' COMMENT '0-disabled 1-enabled future booking',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: migration_ledger_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `migration_ledger_wsh` (
  `version_wsh` varchar(100) NOT NULL COMMENT '迁移版本号',
  `applied_at_wsh` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '应用时间',
  `summary_wsh` varchar(1000) DEFAULT NULL COMMENT '迁移摘要',
  PRIMARY KEY (`version_wsh`) COMMENT '迁移版本号'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据库迁移台账';

-- ---------------------------------------------------------------------------
-- Table: notice_read_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `notice_read_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `notice_id_wsh` bigint NOT NULL COMMENT '公告ID',
  `user_id_wsh` bigint NOT NULL COMMENT '用户ID',
  `read_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '阅读时间',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_notice_read_notice_user` (`notice_id_wsh`,`user_id_wsh`),
  UNIQUE KEY `uk_notice_user` (`notice_id_wsh`,`user_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公告阅读记录';

-- ---------------------------------------------------------------------------
-- Table: notice_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `notice_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `title_wsh` varchar(200) NOT NULL COMMENT '标题',
  `content_wsh` text COMMENT '内容',
  `type_wsh` varchar(20) DEFAULT 'notice' COMMENT '类型: notice-公告 banner-Banner',
  `delivery_type_wsh` varchar(50) DEFAULT NULL COMMENT '投递方式: popup/notification/broadcast 逗号分隔',
  `image_url_wsh` varchar(500) DEFAULT NULL COMMENT '图片URL',
  `link_url_wsh` varchar(500) DEFAULT NULL COMMENT '跳转链接',
  `sort_order_wsh` int DEFAULT '0' COMMENT '排序',
  `status_wsh` tinyint DEFAULT '1' COMMENT '状态 1-显示 0-隐藏',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统公告与Banner';

-- ---------------------------------------------------------------------------
-- Table: notification_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `notification_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL COMMENT '接收用户ID',
  `title_wsh` varchar(200) NOT NULL COMMENT '通知标题',
  `content_wsh` text COMMENT '通知内容',
  `type_wsh` varchar(30) DEFAULT NULL COMMENT '通知类型(order/payment/ticket/system/order_fulfillment)',
  `is_read_wsh` tinyint DEFAULT '0' COMMENT '是否已读 0-否 1-是',
  `related_id_wsh` bigint DEFAULT NULL COMMENT '关联业务ID',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_notification_user` (`user_id_wsh`),
  KEY `idx_notification_read` (`is_read_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='通知表';

-- ---------------------------------------------------------------------------
-- Table: operation_log_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `operation_log_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint DEFAULT NULL COMMENT '用户ID',
  `username_wsh` varchar(50) DEFAULT NULL COMMENT '用户名',
  `module_wsh` varchar(50) DEFAULT NULL COMMENT '模块',
  `operation_wsh` varchar(50) DEFAULT NULL COMMENT '操作类型',
  `description_wsh` varchar(500) DEFAULT NULL COMMENT '操作描述',
  `method_wsh` varchar(10) DEFAULT NULL COMMENT '请求方法',
  `request_url_wsh` varchar(500) DEFAULT NULL COMMENT '请求URL',
  `request_params_wsh` text COMMENT '请求参数',
  `request_body_wsh` text COMMENT '请求体',
  `response_body_wsh` text COMMENT '响应体',
  `ip_address_wsh` varchar(50) DEFAULT NULL COMMENT 'IP地址',
  `duration_wsh` bigint DEFAULT NULL COMMENT '耗时(ms)',
  `status_wsh` tinyint DEFAULT '1' COMMENT '1=成功 0=失败',
  `error_msg_wsh` varchar(2000) DEFAULT NULL COMMENT '错误信息',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_user` (`user_id_wsh`),
  KEY `idx_module` (`module_wsh`),
  KEY `idx_created` (`created_at_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作审计日志表';

-- ---------------------------------------------------------------------------
-- Table: order_snapshot_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `order_snapshot_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_id_wsh` bigint NOT NULL COMMENT '订单ID',
  `order_no_wsh` varchar(50) NOT NULL COMMENT '订单号',
  `owner_snapshot_wsh` text COMMENT '下单用户快照JSON',
  `pet_snapshot_wsh` text COMMENT '宠物快照JSON',
  `merchant_snapshot_wsh` text COMMENT '商户快照JSON',
  `keeper_snapshot_wsh` text COMMENT '寄养员快照JSON',
  `service_snapshot_wsh` text COMMENT '服务快照JSON',
  `address_snapshot_wsh` text COMMENT '地址和履约信息快照JSON',
  `price_snapshot_wsh` text COMMENT '价格快照JSON',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_order_snapshot_order` (`order_id_wsh`),
  KEY `idx_order_snapshot_no` (`order_no_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单不可变快照';

-- ---------------------------------------------------------------------------
-- Table: payment_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `payment_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_id_wsh` bigint NOT NULL,
  `order_no_wsh` varchar(50) NOT NULL,
  `pay_no_wsh` varchar(100) DEFAULT NULL,
  `amount_wsh` decimal(10,2) NOT NULL,
  `method_wsh` varchar(20) DEFAULT 'wechat' COMMENT 'wechat/alipay/balance',
  `status_wsh` varchar(20) DEFAULT 'pending' COMMENT 'pending/success/failed',
  `paid_at_wsh` datetime DEFAULT NULL,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `purpose_wsh` varchar(32) NOT NULL DEFAULT 'order' COMMENT 'order=原预付；night_overtime=晚接补费',
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_payment_pay_no` (`pay_no_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: pet_order_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `pet_order_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_no_wsh` varchar(50) NOT NULL,
  `owner_id_wsh` bigint NOT NULL,
  `pet_id_wsh` bigint NOT NULL,
  `keeper_id_wsh` bigint DEFAULT NULL COMMENT '负责人；NULL 表示待分配（抢单/指派/超时自动分配）',
  `merchant_id_wsh` bigint NOT NULL,
  `service_id_wsh` bigint DEFAULT NULL,
  `start_date_wsh` date NOT NULL,
  `end_date_wsh` date NOT NULL,
  `billing_unit_wsh` varchar(20) DEFAULT NULL COMMENT 'Billing unit frozen at order creation; historical orders may keep confirmed legacy snapshot values',
  `quantity_wsh` int DEFAULT '1' COMMENT 'Billing quantity: night = nights / session = 1 / hour = slot count',
  `unit_price_wsh` decimal(10,2) DEFAULT NULL COMMENT '单价快照(每个计费单位)',
  `duration_minutes_wsh` int DEFAULT NULL COMMENT '下单时单个单位时长快照(分钟)',
  `total_amount_wsh` decimal(10,2) NOT NULL,
  `discount_wsh` decimal(10,2) DEFAULT '0.00',
  `coupon_id_wsh` bigint DEFAULT NULL,
  `coupon_template_id_wsh` bigint DEFAULT NULL,
  `coupon_discount_wsh` decimal(10,2) DEFAULT '0.00',
  `membership_id_wsh` bigint DEFAULT NULL,
  `membership_plan_id_wsh` bigint DEFAULT NULL,
  `membership_discount_wsh` decimal(10,2) DEFAULT '0.00',
  `membership_snapshot_wsh` text,
  `platform_subsidy_wsh` decimal(10,2) DEFAULT '0.00',
  `settlement_amount_wsh` decimal(10,2) DEFAULT NULL,
  `promotion_snapshot_wsh` text,
  `final_amount_wsh` decimal(10,2) NOT NULL,
  `status_wsh` varchar(20) DEFAULT 'pending' COMMENT 'pending/paid/confirmed/delivered/received/in_progress/completed/cancelled/refunding/refunded',
  `handover_code_wsh` varchar(4) DEFAULT NULL COMMENT 'handover verification code',
  `delivery_address_wsh` varchar(500) DEFAULT NULL COMMENT 'pet delivery/dropoff address',
  `delivery_latitude_wsh` decimal(10,7) DEFAULT NULL COMMENT 'delivery latitude snapshot',
  `delivery_longitude_wsh` decimal(10,7) DEFAULT NULL COMMENT 'delivery longitude snapshot',
  `delivery_location_source_wsh` varchar(50) DEFAULT NULL COMMENT 'delivery location source',
  `delivery_time_wsh` datetime DEFAULT NULL COMMENT 'scheduled pet delivery/dropoff time',
  `receiver_available_start_wsh` datetime DEFAULT NULL COMMENT 'keeper/receiver available start time',
  `receiver_available_end_wsh` datetime DEFAULT NULL COMMENT 'keeper/receiver available end time',
  `emergency_contact_name_wsh` varchar(50) DEFAULT NULL COMMENT 'emergency contact name',
  `emergency_contact_phone_wsh` varchar(20) DEFAULT NULL COMMENT 'emergency contact phone',
  `pickup_address_wsh` varchar(500) DEFAULT NULL COMMENT 'pet pickup/return address',
  `pickup_latitude_wsh` decimal(10,7) DEFAULT NULL COMMENT 'pickup latitude snapshot',
  `pickup_longitude_wsh` decimal(10,7) DEFAULT NULL COMMENT 'pickup longitude snapshot',
  `pickup_location_source_wsh` varchar(50) DEFAULT NULL COMMENT 'pickup location source',
  `pickup_time_wsh` datetime DEFAULT NULL COMMENT 'scheduled pet pickup/return time',
  `delivered_at_wsh` datetime DEFAULT NULL COMMENT 'owner marked delivered at',
  `delivered_address_wsh` varchar(500) DEFAULT NULL COMMENT 'owner delivered address snapshot',
  `delivered_latitude_wsh` decimal(10,7) DEFAULT NULL COMMENT 'owner delivered latitude snapshot',
  `delivered_longitude_wsh` decimal(10,7) DEFAULT NULL COMMENT 'owner delivered longitude snapshot',
  `delivered_accuracy_wsh` decimal(10,2) DEFAULT NULL COMMENT 'owner delivered location accuracy meters',
  `received_at_wsh` datetime DEFAULT NULL COMMENT 'keeper/merchant confirmed receipt at',
  `received_address_wsh` varchar(500) DEFAULT NULL COMMENT 'keeper received address snapshot',
  `received_latitude_wsh` decimal(10,7) DEFAULT NULL COMMENT 'keeper received latitude snapshot',
  `received_longitude_wsh` decimal(10,7) DEFAULT NULL COMMENT 'keeper received longitude snapshot',
  `received_accuracy_wsh` decimal(10,2) DEFAULT NULL COMMENT 'keeper received location accuracy meters',
  `received_distance_m_wsh` decimal(10,1) DEFAULT NULL COMMENT 'distance from keeper to handover point in meters',
  `started_at_wsh` datetime DEFAULT NULL COMMENT 'care service started at',
  `start_photo_wsh` varchar(1000) DEFAULT NULL COMMENT 'care service start pet photo URL',
  `completed_at_wsh` datetime DEFAULT NULL COMMENT 'order completed at',
  `final_report_generated_wsh` tinyint DEFAULT '0' COMMENT 'whether AI final report generated',
  `remark_wsh` text,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `pickup_code_wsh` varchar(4) DEFAULT NULL COMMENT '独立接走交接码，与送达码不同，字符串保留前导0',
  `checkout_confirmed_at_wsh` datetime DEFAULT NULL COMMENT '首次合法接走确认的服务端时间T，冻结后不修改',
  `overtime_hours_wsh` int NOT NULL DEFAULT '0' COMMENT '实际晚接小时数H（非预订夜数、非预约估算）',
  `overtime_amount_wsh` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '冻结的晚接补费金额',
  `overtime_payment_id_wsh` bigint DEFAULT NULL COMMENT '唯一一笔晚接补费支付记录ID；0费时为NULL',
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `order_no_wsh` (`order_no_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: pet_service_media_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `pet_service_media_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT COMMENT '图片ID',
  `service_id_wsh` bigint NOT NULL COMMENT '服务产品ID(pet_service_wsh.id_wsh)',
  `file_id_wsh` bigint NOT NULL COMMENT '文件记录ID(file_record_wsh.id_wsh)',
  `sort_order_wsh` int NOT NULL DEFAULT '0' COMMENT '排序序号(0..N 连续)',
  `is_cover_wsh` tinyint NOT NULL DEFAULT '0' COMMENT '是否封面: 0-否 1-是',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id_wsh`) COMMENT '图片ID',
  UNIQUE KEY `uk_service_file` (`service_id_wsh`,`file_id_wsh`) COMMENT '同一服务不重复引用同一文件',
  UNIQUE KEY `uk_service_sort` (`service_id_wsh`,`sort_order_wsh`) COMMENT '同一服务内排序唯一',
  KEY `idx_media_file` (`file_id_wsh`) COMMENT '文件索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='服务产品图片表';

-- ---------------------------------------------------------------------------
-- Table: pet_service_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `pet_service_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `merchant_id_wsh` bigint NOT NULL,
  `name_wsh` varchar(100) NOT NULL,
  `type_wsh` varchar(50) DEFAULT NULL COMMENT '兼容旧字段，新数据从service_category_wsh.code_wsh派生',
  `category_id_wsh` bigint DEFAULT NULL COMMENT '关联service_category_wsh.id_wsh',
  `description_wsh` text,
  `price_wsh` decimal(10,2) NOT NULL,
  `unit_wsh` varchar(20) DEFAULT NULL COMMENT 'Billing unit night/session/hour; set explicitly by application code',
  `duration_minutes_wsh` int DEFAULT NULL COMMENT 'session/hour 单次时长(分钟)，night 为 1440',
  `booking_mode_wsh` varchar(20) DEFAULT NULL COMMENT 'interval(night)/slot(session, hour); derived from BookingUnit.bookingMode()',
  `images_wsh` text,
  `status_wsh` tinyint DEFAULT '1' COMMENT '0-offline 1-online',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_category_id` (`category_id_wsh`),
  KEY `idx_merchant_id` (`merchant_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: pet_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `pet_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `owner_id_wsh` bigint NOT NULL,
  `name_wsh` varchar(50) NOT NULL,
  `type_wsh` varchar(50) NOT NULL COMMENT 'dog/cat/other',
  `breed_wsh` varchar(100) DEFAULT NULL,
  `age_wsh` int DEFAULT NULL,
  `weight_wsh` decimal(10,2) DEFAULT NULL,
  `gender_wsh` tinyint DEFAULT NULL COMMENT '0-female 1-male',
  `sterilized_wsh` tinyint DEFAULT '0',
  `vaccinated_wsh` tinyint DEFAULT '0',
  `avatar_wsh` varchar(500) DEFAULT NULL,
  `description_wsh` text,
  `allergies_wsh` text,
  `habits_wsh` text,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: qualification_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `qualification_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `owner_type_wsh` varchar(30) NOT NULL COMMENT 'merchant/keeper/adopter',
  `owner_id_wsh` bigint NOT NULL COMMENT '所属业务主体ID',
  `user_id_wsh` bigint DEFAULT NULL COMMENT '提交用户ID',
  `qual_type_wsh` varchar(50) NOT NULL COMMENT '资质类型',
  `title_wsh` varchar(100) DEFAULT NULL COMMENT '展示标题',
  `file_url_wsh` varchar(1000) DEFAULT NULL COMMENT '资质图片URL',
  `summary_wsh` varchar(500) DEFAULT NULL COMMENT '摘要',
  `status_wsh` varchar(20) DEFAULT 'pending' COMMENT 'pending/approved/rejected',
  `visibility_wsh` varchar(20) DEFAULT 'masked_public' COMMENT 'private/masked_public/public',
  `reviewer_id_wsh` bigint DEFAULT NULL COMMENT '审核人',
  `review_remark_wsh` varchar(500) DEFAULT NULL COMMENT '审核备注',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_qualification_owner` (`owner_type_wsh`,`owner_id_wsh`),
  KEY `idx_qualification_user` (`user_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='资质证明';

-- ---------------------------------------------------------------------------
-- Table: rating_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `rating_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_id_wsh` bigint DEFAULT NULL,
  `user_id_wsh` bigint NOT NULL,
  `target_id_wsh` bigint NOT NULL,
  `target_type_wsh` varchar(20) NOT NULL COMMENT 'merchant/keeper/service',
  `score_wsh` tinyint NOT NULL,
  `content_wsh` text,
  `images_wsh` text,
  `deleted_wsh` tinyint DEFAULT '0',
  `reply_wsh` text COMMENT '商家回复',
  `reply_at_wsh` datetime DEFAULT NULL COMMENT '回复时间',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_rating_order_user_type` (`order_id_wsh`,`user_id_wsh`,`target_type_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: refund_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `refund_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_id_wsh` bigint NOT NULL,
  `order_no_wsh` varchar(50) NOT NULL,
  `amount_wsh` decimal(10,2) NOT NULL,
  `reason_wsh` text,
  `status_wsh` varchar(20) DEFAULT 'pending' COMMENT 'pending/approved/rejected/completed',
  `order_status_before_refund_wsh` varchar(30) DEFAULT NULL,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: role_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `role_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `name_wsh` varchar(50) NOT NULL,
  `code_wsh` varchar(50) NOT NULL,
  `description_wsh` varchar(255) DEFAULT NULL,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `name_wsh` (`name_wsh`),
  UNIQUE KEY `code_wsh` (`code_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: service_category_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `service_category_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `parent_id_wsh` bigint DEFAULT NULL COMMENT '父级分类ID，NULL为顶级分类',
  `name_wsh` varchar(50) NOT NULL COMMENT '分类名称（中文）',
  `code_wsh` varchar(50) NOT NULL COMMENT '分类编码，全大写下划线风格，用作稳定代码引用',
  `sort_wsh` int DEFAULT '0' COMMENT '排序号',
  `status_wsh` tinyint DEFAULT '1' COMMENT '0-禁用 1-启用',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `code_wsh` (`code_wsh`),
  KEY `idx_parent_id` (`parent_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='服务分类表';

-- ---------------------------------------------------------------------------
-- Table: ticket_message_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `ticket_message_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `ticket_id_wsh` bigint NOT NULL COMMENT '工单ID',
  `user_id_wsh` bigint NOT NULL COMMENT '发送人ID',
  `content_wsh` text NOT NULL COMMENT '消息内容',
  `file_url_wsh` varchar(500) DEFAULT NULL COMMENT '图片附件URL',
  `is_read_wsh` tinyint DEFAULT '0' COMMENT '是否已读 0-否 1-是',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工单消息';

-- ---------------------------------------------------------------------------
-- Table: ticket_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `ticket_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `merchant_id_wsh` bigint DEFAULT NULL COMMENT 'Merchant ID',
  `order_id_wsh` bigint DEFAULT NULL COMMENT 'Order ID',
  `result_wsh` varchar(2000) DEFAULT NULL COMMENT 'Process result',
  `user_id_wsh` bigint NOT NULL COMMENT '创建用户ID',
  `title_wsh` varchar(200) NOT NULL COMMENT '工单标题',
  `content_wsh` text COMMENT '工单内容',
  `category_wsh` varchar(50) DEFAULT NULL COMMENT '分类: complaint-投诉 question-咨询 suggestion-建议 other-其他',
  `priority_wsh` varchar(20) DEFAULT 'medium' COMMENT '优先级: low/medium/high/urgent',
  `status_wsh` varchar(20) DEFAULT 'pending' COMMENT '状态: pending-待处理 processing-处理中 resolved-已解决 closed-已关闭',
  `assignee_id_wsh` bigint DEFAULT NULL COMMENT '处理人ID',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客服工单';

-- ---------------------------------------------------------------------------
-- Table: tip_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `tip_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `order_id_wsh` bigint NOT NULL COMMENT '订单ID',
  `from_user_id_wsh` bigint NOT NULL COMMENT '打赏用户',
  `to_user_id_wsh` bigint NOT NULL COMMENT '接收用户',
  `amount_wsh` decimal(10,2) NOT NULL COMMENT '打赏金额',
  `message_wsh` varchar(200) DEFAULT NULL COMMENT '打赏留言',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='打赏记录';

-- ---------------------------------------------------------------------------
-- Table: user_coupon_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `user_coupon_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `template_id_wsh` bigint NOT NULL,
  `user_id_wsh` bigint NOT NULL,
  `status_wsh` varchar(20) DEFAULT 'available',
  `source_wsh` varchar(20) DEFAULT 'claim',
  `order_id_wsh` bigint DEFAULT NULL,
  `order_no_wsh` varchar(50) DEFAULT NULL,
  `discount_amount_wsh` decimal(10,2) DEFAULT NULL,
  `locked_at_wsh` datetime DEFAULT NULL,
  `used_at_wsh` datetime DEFAULT NULL,
  `expire_at_wsh` datetime DEFAULT NULL,
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  KEY `idx_user_coupon_user_status` (`user_id_wsh`,`status_wsh`),
  KEY `idx_user_coupon_template_user` (`template_id_wsh`,`user_id_wsh`),
  KEY `idx_user_coupon_order` (`order_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户优惠券';

-- ---------------------------------------------------------------------------
-- Table: user_membership_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `user_membership_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL COMMENT '用户ID',
  `plan_id_wsh` bigint DEFAULT NULL COMMENT '当前套餐ID',
  `plan_code_wsh` varchar(50) DEFAULT NULL COMMENT '当前套餐编码',
  `level_wsh` int DEFAULT '0' COMMENT '当前等级',
  `status_wsh` varchar(20) DEFAULT 'inactive' COMMENT 'inactive/active/expired/cancelled',
  `started_at_wsh` datetime DEFAULT NULL COMMENT '生效时间',
  `expires_at_wsh` datetime DEFAULT NULL COMMENT '到期时间',
  `auto_renew_wsh` tinyint DEFAULT '0' COMMENT '是否自动续费',
  `source_wsh` varchar(30) DEFAULT 'purchase' COMMENT '来源',
  `last_order_id_wsh` bigint DEFAULT NULL COMMENT '最近会员订单ID',
  `benefit_snapshot_wsh` text COMMENT '当前权益快照JSON',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_user_membership_user` (`user_id_wsh`),
  KEY `idx_user_membership_status` (`status_wsh`,`expires_at_wsh`),
  KEY `idx_user_membership_plan` (`plan_id_wsh`,`status_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户当前会员状态';

-- ---------------------------------------------------------------------------
-- Table: user_role_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `user_role_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL,
  `role_id_wsh` bigint NOT NULL,
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `deleted_wsh` int DEFAULT '0',
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_user_role` (`user_id_wsh`,`role_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: user_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `user_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `username_wsh` varchar(50) NOT NULL,
  `password_wsh` varchar(255) NOT NULL,
  `payment_password_wsh` varchar(255) DEFAULT NULL,
  `nickname_wsh` varchar(50) DEFAULT NULL,
  `phone_wsh` varchar(20) DEFAULT NULL,
  `avatar_wsh` varchar(500) DEFAULT NULL,
  `gender_wsh` tinyint DEFAULT '0' COMMENT '0-unknown 1-male 2-female',
  `email_wsh` varchar(100) DEFAULT NULL,
  `real_name_wsh` varchar(50) DEFAULT NULL,
  `id_card_no_wsh` varchar(32) DEFAULT NULL,
  `real_name_status_wsh` tinyint DEFAULT '0' COMMENT '0-unverified 1-pending 2-verified 3-rejected',
  `reject_reason_wsh` varchar(500) DEFAULT NULL COMMENT '实名认证驳回原因',
  `address_wsh` varchar(255) DEFAULT NULL,
  `latitude_wsh` decimal(10,6) DEFAULT NULL,
  `longitude_wsh` decimal(10,6) DEFAULT NULL,
  `status_wsh` tinyint DEFAULT '1' COMMENT '0-disabled 1-enabled',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `username_wsh` (`username_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------------
-- Table: wallet_transaction_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `wallet_transaction_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `wallet_id_wsh` bigint DEFAULT NULL COMMENT '钱包ID',
  `user_id_wsh` bigint NOT NULL COMMENT '用户ID',
  `type_wsh` varchar(32) DEFAULT 'income' COMMENT '流水类型: income/expense/withdraw/refund/payment/recharge/tip/membership_payment/admin_adjust/coupon_subsidy*/{reason}_subsidy',
  `amount_wsh` decimal(12,2) NOT NULL COMMENT '金额',
  `balance_before_wsh` decimal(12,2) DEFAULT NULL COMMENT 'Balance before change',
  `balance_after_wsh` decimal(12,2) DEFAULT NULL COMMENT '变动后余额',
  `frozen_before_wsh` decimal(12,2) DEFAULT NULL COMMENT 'Frozen amount before change',
  `frozen_after_wsh` decimal(12,2) DEFAULT NULL COMMENT 'Frozen amount after change',
  `direction_wsh` varchar(20) DEFAULT NULL COMMENT 'Ledger direction',
  `status_wsh` varchar(20) DEFAULT 'success' COMMENT 'Ledger status',
  `business_type_wsh` varchar(50) DEFAULT NULL COMMENT 'Business type',
  `business_id_wsh` varchar(100) DEFAULT NULL COMMENT 'Business id',
  `request_id_wsh` varchar(120) DEFAULT NULL COMMENT 'Idempotency request id',
  `operator_id_wsh` bigint DEFAULT NULL COMMENT '操作人用户ID，仅管理员调账时记录',
  `order_id_wsh` bigint DEFAULT NULL COMMENT '关联订单',
  `description_wsh` varchar(500) DEFAULT NULL COMMENT '描述',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_wallet_tx_request` (`request_id_wsh`),
  KEY `idx_wallet_tx_user` (`user_id_wsh`),
  KEY `idx_wallet_tx_business` (`business_type_wsh`,`business_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='钱包流水';

-- ---------------------------------------------------------------------------
-- Table: wallet_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `wallet_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL COMMENT '用户ID',
  `balance_wsh` decimal(12,2) DEFAULT '0.00' COMMENT '余额',
  `frozen_amount_wsh` decimal(12,2) DEFAULT '0.00' COMMENT '冻结金额',
  `version_wsh` int DEFAULT '0' COMMENT '乐观锁',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`),
  UNIQUE KEY `uk_wallet_user` (`user_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户钱包';

-- ---------------------------------------------------------------------------
-- Table: withdrawal_wsh
-- ---------------------------------------------------------------------------
CREATE TABLE `withdrawal_wsh` (
  `id_wsh` bigint NOT NULL AUTO_INCREMENT,
  `user_id_wsh` bigint NOT NULL COMMENT '用户ID',
  `amount_wsh` decimal(12,2) NOT NULL COMMENT '提现金额',
  `fee_wsh` decimal(12,2) DEFAULT '0.00' COMMENT '手续费',
  `actual_amount_wsh` decimal(12,2) DEFAULT NULL COMMENT '实际到账',
  `bank_name_wsh` varchar(100) DEFAULT NULL COMMENT '银行名称',
  `bank_card_wsh` varchar(100) DEFAULT NULL COMMENT '银行卡号',
  `account_name_wsh` varchar(100) DEFAULT NULL COMMENT '持卡人',
  `status_wsh` varchar(20) DEFAULT 'pending' COMMENT '状态: pending-待审核 approved-已通过 rejected-已驳回 completed-已完成',
  `remark_wsh` varchar(500) DEFAULT NULL COMMENT '备注',
  `deleted_wsh` tinyint DEFAULT '0',
  `created_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at_wsh` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='提现记录';

SET FOREIGN_KEY_CHECKS = 1;
