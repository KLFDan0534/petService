-- H2 MySQL 模式，与 db/schema.sql 保持相同的表、字段和索引。
CREATE TABLE IF NOT EXISTS `user_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username_wsh` VARCHAR(50) NOT NULL UNIQUE,
    `password_wsh` VARCHAR(255) NOT NULL,
    `payment_password_wsh` VARCHAR(255),
    `nickname_wsh` VARCHAR(50),
    `phone_wsh` VARCHAR(20),
    `avatar_wsh` VARCHAR(500),
    `gender_wsh` TINYINT DEFAULT 0,
    `email_wsh` VARCHAR(100),
    `real_name_wsh` VARCHAR(50),
    `id_card_no_wsh` VARCHAR(32),
    `real_name_status_wsh` TINYINT DEFAULT 0,
    `reject_reason_wsh` VARCHAR(500),
    `address_wsh` VARCHAR(255),
    `latitude_wsh` DECIMAL(10, 6),
    `longitude_wsh` DECIMAL(10, 6),
    `status_wsh` TINYINT DEFAULT 1,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `role_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name_wsh` VARCHAR(50) NOT NULL UNIQUE,
    `code_wsh` VARCHAR(50) NOT NULL UNIQUE,
    `description_wsh` VARCHAR(255),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `user_role_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT NOT NULL,
    `role_id_wsh` BIGINT NOT NULL,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted_wsh` INT DEFAULT 0,
    UNIQUE KEY `uk_user_role` (`user_id_wsh`, `role_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `category_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name_wsh` VARCHAR(50) NOT NULL,
    `parent_id_wsh` BIGINT DEFAULT 0,
    `sort_order_wsh` INT DEFAULT 0,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `pet_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `owner_id_wsh` BIGINT NOT NULL,
    `name_wsh` VARCHAR(50) NOT NULL,
    `type_wsh` VARCHAR(50) NOT NULL,
    `breed_wsh` VARCHAR(100),
    `age_wsh` INT,
    `weight_wsh` DECIMAL(10, 2),
    `gender_wsh` TINYINT,
    `sterilized_wsh` TINYINT DEFAULT 0,
    `vaccinated_wsh` TINYINT DEFAULT 0,
    `avatar_wsh` VARCHAR(500),
    `description_wsh` TEXT,
    `allergies_wsh` TEXT,
    `habits_wsh` TEXT,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `merchant_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT NOT NULL,
    `name_wsh` VARCHAR(100) NOT NULL,
    `phone_wsh` VARCHAR(20),
    `address_wsh` VARCHAR(255),
    `latitude_wsh` DECIMAL(10, 6),
    `longitude_wsh` DECIMAL(10, 6),
    `description_wsh` TEXT,
    `business_license_wsh` VARCHAR(500),
    `rating_wsh` DECIMAL(3, 2) DEFAULT 5.00,
    `status_wsh` TINYINT DEFAULT 0,
    `store_mode_wsh` TINYINT DEFAULT 0,
    `store_status_wsh` TINYINT DEFAULT 0,
    `future_booking_enabled_wsh` TINYINT NOT NULL DEFAULT 1,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `keeper_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `merchant_id_wsh` BIGINT NOT NULL,
    `user_id_wsh` BIGINT NOT NULL,
    `name_wsh` VARCHAR(50) NOT NULL,
    `phone_wsh` VARCHAR(20),
    `avatar_wsh` VARCHAR(500),
    `experience_years_wsh` INT DEFAULT 0,
    `rating_wsh` DECIMAL(3, 2) DEFAULT 5.00,
    `completion_rate_wsh` DECIMAL(5, 2) DEFAULT 100.00,
    `complaint_rate_wsh` DECIMAL(5, 2) DEFAULT 0.00,
    `max_pets_wsh` INT DEFAULT 5,
    `current_pets_wsh` INT DEFAULT 0,
    `status_wsh` TINYINT DEFAULT 1,
    `offline_source_wsh` TINYINT DEFAULT 0,
    `bio_wsh` TEXT,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `service_category_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `parent_id_wsh` BIGINT DEFAULT NULL,
    `name_wsh` VARCHAR(50) NOT NULL,
    `code_wsh` VARCHAR(50) NOT NULL UNIQUE,
    `sort_wsh` INT DEFAULT 0,
    `status_wsh` TINYINT DEFAULT 1,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_parent_id` (`parent_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `pet_service_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `merchant_id_wsh` BIGINT NOT NULL,
    `name_wsh` VARCHAR(100) NOT NULL,
    `type_wsh` VARCHAR(50),
    `category_id_wsh` BIGINT DEFAULT NULL,
    `description_wsh` TEXT,
    `price_wsh` DECIMAL(10, 2) NOT NULL,
    `unit_wsh` VARCHAR(20),
    `duration_minutes_wsh` INT,
    `booking_mode_wsh` VARCHAR(20),
    `images_wsh` TEXT,
    `status_wsh` TINYINT DEFAULT 1,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_category_id` (`category_id_wsh`),
    INDEX `idx_merchant_id` (`merchant_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `pet_order_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_no_wsh` VARCHAR(50) NOT NULL UNIQUE,
    `owner_id_wsh` BIGINT NOT NULL,
    `pet_id_wsh` BIGINT NOT NULL,
    `keeper_id_wsh` BIGINT NULL,
    `merchant_id_wsh` BIGINT NOT NULL,
    `service_id_wsh` BIGINT,
    `start_date_wsh` DATE NOT NULL,
    `end_date_wsh` DATE NOT NULL,
    `billing_unit_wsh` VARCHAR(20),
    `quantity_wsh` INT DEFAULT 1,
    `unit_price_wsh` DECIMAL(10, 2),
    `duration_minutes_wsh` INT,
    `total_amount_wsh` DECIMAL(10, 2) NOT NULL,
    `discount_wsh` DECIMAL(10, 2) DEFAULT 0,
    `coupon_id_wsh` BIGINT,
    `coupon_template_id_wsh` BIGINT,
    `coupon_discount_wsh` DECIMAL(10, 2) DEFAULT 0,
    `settlement_amount_wsh` DECIMAL(10, 2),
    `promotion_snapshot_wsh` TEXT,
    `final_amount_wsh` DECIMAL(10, 2) NOT NULL,
    `status_wsh` VARCHAR(20) DEFAULT 'pending',
    `handover_code_wsh` VARCHAR(4),
    `pickup_code_wsh` VARCHAR(4),
    `checkout_confirmed_at_wsh` DATETIME NULL,
    `delivery_address_wsh` VARCHAR(500),
    `delivery_latitude_wsh` DECIMAL(10, 7),
    `delivery_longitude_wsh` DECIMAL(10, 7),
    `delivery_location_source_wsh` VARCHAR(50),
    `delivery_time_wsh` DATETIME,
    `receiver_available_start_wsh` DATETIME,
    `receiver_available_end_wsh` DATETIME,
    `emergency_contact_name_wsh` VARCHAR(50),
    `emergency_contact_phone_wsh` VARCHAR(20),
    `pickup_address_wsh` VARCHAR(500),
    `pickup_latitude_wsh` DECIMAL(10, 7),
    `pickup_longitude_wsh` DECIMAL(10, 7),
    `pickup_location_source_wsh` VARCHAR(50),
    `pickup_time_wsh` DATETIME,
    `delivered_at_wsh` DATETIME,
    `delivered_address_wsh` VARCHAR(500),
    `delivered_latitude_wsh` DECIMAL(10, 7),
    `delivered_longitude_wsh` DECIMAL(10, 7),
    `delivered_accuracy_wsh` DECIMAL(10, 2),
    `received_at_wsh` DATETIME,
    `received_address_wsh` VARCHAR(500),
    `received_latitude_wsh` DECIMAL(10, 7),
    `received_longitude_wsh` DECIMAL(10, 7),
    `received_accuracy_wsh` DECIMAL(10, 2),
    `received_distance_m_wsh` DECIMAL(10, 1),
    `started_at_wsh` DATETIME,
    `start_photo_wsh` VARCHAR(1000),
    `completed_at_wsh` DATETIME,
    `final_report_generated_wsh` TINYINT DEFAULT 0,
    `remark_wsh` TEXT,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_order_pet_status` (`pet_id_wsh`, `status_wsh`),
    INDEX `idx_order_owner_created` (`owner_id_wsh`, `created_at_wsh`),
    INDEX `idx_order_merchant_created` (`merchant_id_wsh`, `created_at_wsh`),
    INDEX `idx_order_keeper_created` (`keeper_id_wsh`, `created_at_wsh`),
    INDEX `idx_order_status_created` (`status_wsh`, `created_at_wsh`),
    INDEX `idx_order_status_updated` (`status_wsh`, `updated_at_wsh`),
    INDEX `idx_order_pet_date` (`pet_id_wsh`, `start_date_wsh`, `end_date_wsh`),
    INDEX `idx_order_keeper_date` (`keeper_id_wsh`, `start_date_wsh`, `end_date_wsh`)
);

CREATE TABLE IF NOT EXISTS `order_snapshot_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id_wsh` BIGINT NOT NULL,
    `order_no_wsh` VARCHAR(50) NOT NULL,
    `owner_snapshot_wsh` TEXT,
    `pet_snapshot_wsh` TEXT,
    `merchant_snapshot_wsh` TEXT,
    `keeper_snapshot_wsh` TEXT,
    `service_snapshot_wsh` TEXT,
    `address_snapshot_wsh` TEXT,
    `price_snapshot_wsh` TEXT,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_order_snapshot_order` (`order_id_wsh`),
    INDEX `idx_order_snapshot_no` (`order_no_wsh`)
);

CREATE TABLE IF NOT EXISTS `coupon_template_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name_wsh` VARCHAR(100) NOT NULL,
    `type_wsh` VARCHAR(20) NOT NULL DEFAULT 'amount',
    `threshold_amount_wsh` DECIMAL(10, 2) DEFAULT 0,
    `discount_amount_wsh` DECIMAL(10, 2) DEFAULT 0,
    `total_quantity_wsh` INT,
    `issued_quantity_wsh` INT DEFAULT 0,
    `per_user_limit_wsh` INT DEFAULT 1,
    `valid_from_wsh` DATETIME NOT NULL,
    `valid_to_wsh` DATETIME NOT NULL,
    `status_wsh` TINYINT DEFAULT 1,
    `scope_type_wsh` VARCHAR(20) DEFAULT 'platform',
    `merchant_id_wsh` BIGINT,
    `created_by_wsh` BIGINT,
    `remark_wsh` VARCHAR(500),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_coupon_template_status` (`status_wsh`, `valid_from_wsh`, `valid_to_wsh`),
    INDEX `idx_coupon_template_scope` (`scope_type_wsh`, `merchant_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `user_coupon_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `template_id_wsh` BIGINT NOT NULL,
    `user_id_wsh` BIGINT NOT NULL,
    `status_wsh` VARCHAR(20) DEFAULT 'available',
    `source_wsh` VARCHAR(20) DEFAULT 'claim',
    `order_id_wsh` BIGINT,
    `order_no_wsh` VARCHAR(50),
    `discount_amount_wsh` DECIMAL(10, 2),
    `locked_at_wsh` DATETIME,
    `used_at_wsh` DATETIME,
    `expire_at_wsh` DATETIME,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_user_coupon_user_status` (`user_id_wsh`, `status_wsh`),
    INDEX `idx_user_coupon_template_user` (`template_id_wsh`, `user_id_wsh`),
    INDEX `idx_user_coupon_order` (`order_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `coupon_usage_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_coupon_id_wsh` BIGINT NOT NULL,
    `template_id_wsh` BIGINT NOT NULL,
    `user_id_wsh` BIGINT NOT NULL,
    `order_id_wsh` BIGINT NOT NULL,
    `order_no_wsh` VARCHAR(50) NOT NULL,
    `discount_amount_wsh` DECIMAL(10, 2) NOT NULL,
    `status_wsh` VARCHAR(20) DEFAULT 'used',
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_coupon_usage_user_coupon` (`user_coupon_id_wsh`, `order_id_wsh`),
    INDEX `idx_coupon_usage_order` (`order_id_wsh`),
    INDEX `idx_coupon_usage_user` (`user_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `payment_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id_wsh` BIGINT NOT NULL,
    `order_no_wsh` VARCHAR(50) NOT NULL,
    `pay_no_wsh` VARCHAR(100),
    `amount_wsh` DECIMAL(10, 2) NOT NULL,
    `method_wsh` VARCHAR(20) DEFAULT 'wechat',
    `purpose_wsh` VARCHAR(32) NOT NULL DEFAULT 'order',
    `status_wsh` VARCHAR(20) DEFAULT 'pending',
    `paid_at_wsh` DATETIME,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_payment_pay_no` (`pay_no_wsh`)
);

CREATE TABLE IF NOT EXISTS `refund_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id_wsh` BIGINT NOT NULL,
    `order_no_wsh` VARCHAR(50) NOT NULL,
    `amount_wsh` DECIMAL(10, 2) NOT NULL,
    `reason_wsh` TEXT,
    `reject_reason_wsh` VARCHAR(500),
    `status_wsh` VARCHAR(20) DEFAULT 'pending',
    `order_status_before_refund_wsh` VARCHAR(30),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `complaint_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id_wsh` BIGINT,
    `merchant_id_wsh` BIGINT,
    `owner_id_wsh` BIGINT NOT NULL,
    `target_id_wsh` BIGINT,
    `target_type_wsh` VARCHAR(20),
    `title_wsh` VARCHAR(200),
    `content_wsh` TEXT,
    `images_wsh` TEXT,
    `status_wsh` VARCHAR(20) DEFAULT 'pending',
    `result_wsh` TEXT,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_complaint_owner_created` (`owner_id_wsh`, `created_at_wsh`),
    INDEX `idx_complaint_merchant_created` (`merchant_id_wsh`, `created_at_wsh`)
);

CREATE TABLE IF NOT EXISTS `chat_message_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `from_user_id_wsh` BIGINT NOT NULL,
    `to_user_id_wsh` BIGINT NOT NULL,
    `order_id_wsh` BIGINT,
    `content_wsh` TEXT,
    `type_wsh` VARCHAR(20) DEFAULT 'text',
    `file_url_wsh` VARCHAR(500),
    `read_wsh` TINYINT DEFAULT 0,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_chat_order_created` (`order_id_wsh`, `created_at_wsh`),
    INDEX `idx_chat_order_id` (`order_id_wsh`, `id_wsh`),
    INDEX `idx_chat_to_read` (`to_user_id_wsh`, `read_wsh`),
    INDEX `idx_chat_order_pair` (`order_id_wsh`, `from_user_id_wsh`, `to_user_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `favorite_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT NOT NULL,
    `target_id_wsh` BIGINT NOT NULL,
    `target_type_wsh` VARCHAR(20) NOT NULL,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_user_target` (`user_id_wsh`, `target_id_wsh`, `target_type_wsh`)
);

CREATE TABLE IF NOT EXISTS `rating_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id_wsh` BIGINT,
    `user_id_wsh` BIGINT NOT NULL,
    `target_id_wsh` BIGINT NOT NULL,
    `target_type_wsh` VARCHAR(20) NOT NULL,
    `score_wsh` TINYINT NOT NULL,
    `content_wsh` TEXT,
    `images_wsh` TEXT,
    `deleted_wsh` TINYINT DEFAULT 0,
    `reply_wsh` TEXT,
    `reply_at_wsh` DATETIME,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_rating_order_user_type` (`order_id_wsh`, `user_id_wsh`, `target_type_wsh`)
);

CREATE TABLE IF NOT EXISTS `ai_report_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id_wsh` BIGINT NOT NULL,
    `pet_id_wsh` BIGINT NOT NULL,
    `keeper_id_wsh` BIGINT NOT NULL,
    `content_wsh` TEXT,
    `type_wsh` VARCHAR(50),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `address_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT NOT NULL,
    `label_wsh` VARCHAR(50) DEFAULT '',
    `name_wsh` VARCHAR(50) NOT NULL,
    `phone_wsh` VARCHAR(20) NOT NULL,
    `address_wsh` VARCHAR(500) NOT NULL,
    `detail_wsh` VARCHAR(500) DEFAULT '',
    `latitude_wsh` DECIMAL(10, 7),
    `longitude_wsh` DECIMAL(10, 7),
    `is_default_wsh` TINYINT DEFAULT 0,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `notice_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title_wsh` VARCHAR(200) NOT NULL,
    `content_wsh` TEXT,
    `type_wsh` VARCHAR(20) DEFAULT 'notice',
    `delivery_type_wsh` VARCHAR(50),
    `image_url_wsh` VARCHAR(500),
    `link_url_wsh` VARCHAR(500),
    `sort_order_wsh` INT DEFAULT 0,
    `status_wsh` TINYINT DEFAULT 1,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `notice_read_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `notice_id_wsh` BIGINT NOT NULL,
    `user_id_wsh` BIGINT NOT NULL,
    `read_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_notice_read_notice_user` (`notice_id_wsh`, `user_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `notification_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT NOT NULL,
    `title_wsh` VARCHAR(200) NOT NULL,
    `content_wsh` TEXT,
    `type_wsh` VARCHAR(30),
    `is_read_wsh` TINYINT DEFAULT 0,
    `related_id_wsh` BIGINT,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_notification_user` (`user_id_wsh`),
    INDEX `idx_notification_read` (`is_read_wsh`)
);

CREATE TABLE IF NOT EXISTS `file_record_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `original_name_wsh` VARCHAR(255),
    `object_name_wsh` VARCHAR(500) NOT NULL,
    `size_wsh` BIGINT,
    `content_type_wsh` VARCHAR(100),
    `purpose_wsh` VARCHAR(50),
    `merchant_id_wsh` BIGINT,
    `user_id_wsh` BIGINT,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_file_record_user` (`user_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `qualification_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `owner_type_wsh` VARCHAR(30) NOT NULL,
    `owner_id_wsh` BIGINT NOT NULL,
    `user_id_wsh` BIGINT,
    `qual_type_wsh` VARCHAR(50) NOT NULL,
    `title_wsh` VARCHAR(100),
    `file_url_wsh` VARCHAR(1000),
    `summary_wsh` VARCHAR(500),
    `status_wsh` VARCHAR(20) DEFAULT 'pending',
    `visibility_wsh` VARCHAR(20) DEFAULT 'masked_public',
    `reviewer_id_wsh` BIGINT,
    `review_remark_wsh` VARCHAR(500),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_qualification_owner` (`owner_type_wsh`, `owner_id_wsh`),
    INDEX `idx_qualification_user` (`user_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `care_record_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id_wsh` BIGINT NOT NULL,
    `pet_id_wsh` BIGINT,
    `keeper_id_wsh` BIGINT,
    `type_wsh` VARCHAR(20) DEFAULT 'feed',
    `content_wsh` TEXT,
    `images_wsh` VARCHAR(2000),
    `record_time_wsh` DATETIME,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `wallet_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT NOT NULL,
    `balance_wsh` DECIMAL(12,2) DEFAULT 0.00,
    `frozen_amount_wsh` DECIMAL(12,2) DEFAULT 0.00,
    `version_wsh` INT DEFAULT 0,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_wallet_user` (`user_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `wallet_transaction_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `wallet_id_wsh` BIGINT,
    `user_id_wsh` BIGINT NOT NULL,
    `type_wsh` VARCHAR(32) DEFAULT 'income',
    `amount_wsh` DECIMAL(12,2) NOT NULL,
    `balance_before_wsh` DECIMAL(12,2),
    `balance_after_wsh` DECIMAL(12,2),
    `frozen_before_wsh` DECIMAL(12,2),
    `frozen_after_wsh` DECIMAL(12,2),
    `direction_wsh` VARCHAR(20),
    `status_wsh` VARCHAR(20) DEFAULT 'success',
    `business_type_wsh` VARCHAR(50),
    `business_id_wsh` VARCHAR(100),
    `request_id_wsh` VARCHAR(120),
    `operator_id_wsh` BIGINT,
    `order_id_wsh` BIGINT,
    `description_wsh` VARCHAR(500),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE INDEX `uk_wallet_tx_request` (`request_id_wsh`),
    INDEX `idx_wallet_tx_user` (`user_id_wsh`),
    INDEX `idx_wallet_tx_business` (`business_type_wsh`, `business_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `withdrawal_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT NOT NULL,
    `amount_wsh` DECIMAL(12,2) NOT NULL,
    `fee_wsh` DECIMAL(12,2) DEFAULT 0.00,
    `actual_amount_wsh` DECIMAL(12,2),
    `status_wsh` VARCHAR(20) DEFAULT 'completed',
    `remark_wsh` VARCHAR(500),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `ticket_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `merchant_id_wsh` BIGINT,
    `order_id_wsh` BIGINT,
    `result_wsh` VARCHAR(2000),
    `user_id_wsh` BIGINT NOT NULL,
    `title_wsh` VARCHAR(200) NOT NULL,
    `content_wsh` TEXT,
    `category_wsh` VARCHAR(50),
    `priority_wsh` VARCHAR(20) DEFAULT 'medium',
    `status_wsh` VARCHAR(20) DEFAULT 'pending',
    `assignee_id_wsh` BIGINT,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_ticket_user_created` (`user_id_wsh`, `created_at_wsh`),
    INDEX `idx_ticket_merchant_created` (`merchant_id_wsh`, `created_at_wsh`),
    INDEX `idx_ticket_assignee_status` (`assignee_id_wsh`, `status_wsh`)
);

CREATE TABLE IF NOT EXISTS `merchant_customer_service_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `merchant_id_wsh` BIGINT NOT NULL,
    `user_id_wsh` BIGINT NOT NULL,
    `applicant_note_wsh` VARCHAR(500),
    `review_note_wsh` VARCHAR(500),
    `status_wsh` VARCHAR(20) NOT NULL DEFAULT 'pending',
    `reviewer_id_wsh` BIGINT,
    `reviewed_at_wsh` DATETIME,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_mcs_merchant_user` (`merchant_id_wsh`, `user_id_wsh`),
    INDEX `idx_mcs_user_status` (`user_id_wsh`, `status_wsh`),
    INDEX `idx_mcs_merchant_status` (`merchant_id_wsh`, `status_wsh`)
);

CREATE TABLE IF NOT EXISTS `ticket_message_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `ticket_id_wsh` BIGINT NOT NULL,
    `user_id_wsh` BIGINT NOT NULL,
    `content_wsh` TEXT NOT NULL,
    `file_url_wsh` VARCHAR(500),
    `is_read_wsh` TINYINT,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_ticket_msg_ticket` (`ticket_id_wsh`, `created_at_wsh`)
);

CREATE TABLE IF NOT EXISTS `content_review_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `target_type_wsh` VARCHAR(50) NOT NULL,
    `target_id_wsh` BIGINT NOT NULL,
    `reporter_id_wsh` BIGINT,
    `reason_wsh` VARCHAR(500),
    `status_wsh` VARCHAR(20) DEFAULT 'pending',
    `reviewer_id_wsh` BIGINT,
    `review_remark_wsh` VARCHAR(500),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS `member_plan_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `code_wsh` VARCHAR(50) NOT NULL,
    `name_wsh` VARCHAR(100) NOT NULL,
    `level_wsh` INT NOT NULL DEFAULT 1,
    `price_wsh` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `duration_days_wsh` INT NOT NULL,
    `coupon_template_id_wsh` BIGINT NOT NULL,
    `coupon_count_wsh` TINYINT NOT NULL DEFAULT 1,
    `status_wsh` TINYINT DEFAULT 1,
    `sort_order_wsh` INT DEFAULT 0,
    `remark_wsh` VARCHAR(500),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_member_plan_code` (`code_wsh`),
    INDEX `idx_member_plan_status` (`status_wsh`, `level_wsh`)
);

CREATE TABLE IF NOT EXISTS `user_membership_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT NOT NULL,
    `plan_id_wsh` BIGINT,
    `plan_code_wsh` VARCHAR(50),
    `level_wsh` INT DEFAULT 0,
    `status_wsh` VARCHAR(20) DEFAULT 'inactive',
    `started_at_wsh` DATETIME,
    `expires_at_wsh` DATETIME,
    `source_wsh` VARCHAR(30) DEFAULT 'purchase',
    `last_order_id_wsh` BIGINT,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_user_membership_user` (`user_id_wsh`),
    INDEX `idx_user_membership_status` (`status_wsh`, `expires_at_wsh`),
    INDEX `idx_user_membership_plan` (`plan_id_wsh`, `status_wsh`)
);

CREATE TABLE IF NOT EXISTS `membership_order_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_no_wsh` VARCHAR(50) NOT NULL,
    `user_id_wsh` BIGINT NOT NULL,
    `plan_id_wsh` BIGINT NOT NULL,
    `plan_code_wsh` VARCHAR(50),
    `amount_wsh` DECIMAL(10,2) NOT NULL,
    `pay_method_wsh` VARCHAR(20) DEFAULT 'balance',
    `status_wsh` VARCHAR(20) DEFAULT 'pending',
    `paid_at_wsh` DATETIME,
    `membership_start_at_wsh` DATETIME,
    `membership_end_at_wsh` DATETIME,
    `request_id_wsh` VARCHAR(120),
    `plan_snapshot_wsh` TEXT,
    `remark_wsh` VARCHAR(500),
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_membership_order_no` (`order_no_wsh`),
    UNIQUE KEY `uk_membership_order_request` (`request_id_wsh`),
    INDEX `idx_membership_order_user_status` (`user_id_wsh`, `status_wsh`),
    INDEX `idx_membership_order_plan` (`plan_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `keeper_attendance_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `keeper_id_wsh` BIGINT NOT NULL,
    `merchant_id_wsh` BIGINT NOT NULL,
    `check_in_at_wsh` DATETIME NOT NULL,
    `check_in_latitude_wsh` DECIMAL(10,7) NOT NULL,
    `check_in_longitude_wsh` DECIMAL(10,7) NOT NULL,
    `check_in_address_wsh` VARCHAR(500),
    `check_in_accuracy_wsh` DECIMAL(10,2),
    `check_in_distance_wsh` DECIMAL(10,2) NOT NULL,
    `check_out_at_wsh` DATETIME,
    `check_out_latitude_wsh` DECIMAL(10,7),
    `check_out_longitude_wsh` DECIMAL(10,7),
    `check_out_address_wsh` VARCHAR(500),
    `check_out_accuracy_wsh` DECIMAL(10,2),
    `check_out_distance_wsh` DECIMAL(10,2),
    `radius_meters_wsh` INT NOT NULL,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_keeper_day` (`keeper_id_wsh`, `check_in_at_wsh`),
    INDEX `idx_merchant_day` (`merchant_id_wsh`, `check_in_at_wsh`),
    INDEX `idx_open_shift` (`keeper_id_wsh`, `check_out_at_wsh`)
);

CREATE TABLE IF NOT EXISTS `operation_log_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT,
    `username_wsh` VARCHAR(64),
    `module_wsh` VARCHAR(64),
    `operation_wsh` VARCHAR(64),
    `description_wsh` VARCHAR(500),
    `method_wsh` VARCHAR(16),
    `request_url_wsh` VARCHAR(500),
    `request_params_wsh` TEXT,
    `request_body_wsh` TEXT,
    `response_body_wsh` TEXT,
    `ip_address_wsh` VARCHAR(64),
    `duration_wsh` BIGINT,
    `status_wsh` INT,
    `error_msg_wsh` VARCHAR(1000),
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_oplog_user` (`user_id_wsh`),
    INDEX `idx_oplog_created` (`created_at_wsh`)
);

CREATE TABLE IF NOT EXISTS `complaint_message_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `complaint_id_wsh` BIGINT NOT NULL,
    `from_user_id_wsh` BIGINT NOT NULL,
    `to_user_id_wsh` BIGINT,
    `content_wsh` TEXT,
    `file_url_wsh` VARCHAR(500),
    `is_read_wsh` TINYINT DEFAULT 0,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_cm_complaint` (`complaint_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `business_hours_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `merchant_id_wsh` BIGINT NOT NULL,
    `day_of_week_wsh` INT NOT NULL,
    `open_time_wsh` TIME,
    `close_time_wsh` TIME,
    `is_closed_wsh` TINYINT DEFAULT 0,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_bh_merchant` (`merchant_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `ai_chat_history_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id_wsh` BIGINT,
    `session_id_wsh` VARCHAR(64),
    `role_wsh` VARCHAR(20),
    `content_wsh` TEXT,
    `sources_wsh` VARCHAR(500),
    `need_human_wsh` TINYINT DEFAULT 0,
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_aichat_user_session` (`user_id_wsh`, `session_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `migration_ledger_wsh` (
    `version_wsh` VARCHAR(100) NOT NULL,
    `applied_at_wsh` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `summary_wsh` VARCHAR(1000) DEFAULT NULL,
    PRIMARY KEY (`version_wsh`)
);

CREATE TABLE IF NOT EXISTS `pet_service_media_wsh` (
    `id_wsh` BIGINT NOT NULL AUTO_INCREMENT,
    `service_id_wsh` BIGINT NOT NULL,
    `file_id_wsh` BIGINT NOT NULL,
    `sort_order_wsh` INT NOT NULL DEFAULT 0,
    `is_cover_wsh` TINYINT NOT NULL DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id_wsh`),
    UNIQUE KEY `uk_service_file` (`service_id_wsh`, `file_id_wsh`),
    UNIQUE KEY `uk_service_sort` (`service_id_wsh`, `sort_order_wsh`),
    KEY `idx_media_file` (`file_id_wsh`)
);

CREATE TABLE IF NOT EXISTS `mq_consume_log_wsh` (
    `id_wsh` BIGINT NOT NULL AUTO_INCREMENT,
    `consumer_wsh` VARCHAR(64) NOT NULL,
    `event_key_wsh` VARCHAR(128) NOT NULL,
    `created_at_wsh` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id_wsh`),
    UNIQUE KEY `uk_consumer_event` (`consumer_wsh`, `event_key_wsh`)
);

INSERT IGNORE INTO `role_wsh` (`name_wsh`, `code_wsh`, `description_wsh`) VALUES
('管理员', 'ADMIN', '系统管理员'),
('宠物主', 'OWNER', '宠物主人'),
('寄养员', 'KEEPER', '宠物寄养员'),
('商家', 'MERCHANT', '商家'),
('客服', 'CUSTOMER_SERVICE', '客服人员');

INSERT IGNORE INTO `migration_ledger_wsh` (`version_wsh`, `summary_wsh`)
VALUES ('v6_service_product_media', '服务产品媒体表与迁移台账基线（由 schema.sql 初始化脚本直接建出）');
