-- 回滚 V20261228_004__drop_membership_order.sql
-- 仅恢复表结构与列，历史订单数据需用执行前备份文件导入：
--   mysql -h127.0.0.1 -P3308 -uroot -p pet_service < membership_order_wsh_20261228.sql

CREATE TABLE IF NOT EXISTS `membership_order_wsh` (
    `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_no_wsh` VARCHAR(50) NOT NULL COMMENT '会员订单号',
    `user_id_wsh` BIGINT NOT NULL COMMENT '用户ID',
    `plan_id_wsh` BIGINT NOT NULL COMMENT '套餐ID',
    `plan_code_wsh` VARCHAR(50) COMMENT '套餐编码',
    `amount_wsh` DECIMAL(10,2) NOT NULL COMMENT '支付金额',
    `pay_method_wsh` VARCHAR(20) DEFAULT 'balance' COMMENT '支付方式',
    `status_wsh` VARCHAR(20) DEFAULT 'pending' COMMENT 'pending/paid/cancelled/refunded',
    `paid_at_wsh` DATETIME COMMENT '支付时间',
    `membership_start_at_wsh` DATETIME COMMENT '本次生效时间',
    `membership_end_at_wsh` DATETIME COMMENT '本次到期时间',
    `request_id_wsh` VARCHAR(120) COMMENT '幂等请求ID',
    `plan_snapshot_wsh` TEXT COMMENT '下单套餐快照JSON',
    `remark_wsh` VARCHAR(500) COMMENT '备注',
    `deleted_wsh` TINYINT DEFAULT 0,
    `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_membership_order_no` (`order_no_wsh`),
    UNIQUE KEY `uk_membership_order_request` (`request_id_wsh`),
    INDEX `idx_membership_order_user_status` (`user_id_wsh`, `status_wsh`),
    INDEX `idx_membership_order_plan` (`plan_id_wsh`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员购买与续费订单';

ALTER TABLE `user_membership_wsh` ADD COLUMN `last_order_id_wsh` BIGINT COMMENT '最近会员订单ID' AFTER `source_wsh`;
