-- MySQL 8.0，适用于 2026-12-29 基线先完成 V20261230_001、002 后的库。
-- 先停写并验证全量备份。保留历史列，禁止通过删除或更新业务行解决约束冲突。
DROP PROCEDURE IF EXISTS align_schema_20261230_wsh;
DELIMITER //
CREATE PROCEDURE align_schema_20261230_wsh()
BEGIN
    DECLARE coupon_key VARCHAR(255);
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
                   AND table_name = 'ticket_wsh' AND column_name = 'kind_wsh') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Run V20261230_002 first';
    END IF;
    IF EXISTS (SELECT 1 FROM business_hours_wsh GROUP BY merchant_id_wsh, day_of_week_wsh HAVING COUNT(*) > 1)
       OR EXISTS (SELECT 1 FROM ai_chat_history_wsh WHERE user_id_wsh IS NULL OR session_id_wsh IS NULL
                  OR role_wsh IS NULL OR content_wsh IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Reconcile duplicate business hours or incomplete AI messages first';
    END IF;

    SELECT GROUP_CONCAT(column_name ORDER BY seq_in_index) INTO coupon_key
    FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'coupon_usage_wsh'
        AND index_name = 'uk_coupon_usage_user_coupon' AND non_unique = 0;
    IF coupon_key IS NULL OR coupon_key NOT IN ('user_coupon_id_wsh', 'user_coupon_id_wsh,order_id_wsh') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Unexpected coupon usage key';
    END IF;
    IF coupon_key = 'user_coupon_id_wsh' THEN
        ALTER TABLE coupon_usage_wsh DROP INDEX uk_coupon_usage_user_coupon,
            ADD UNIQUE KEY uk_coupon_usage_user_coupon (user_coupon_id_wsh, order_id_wsh);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
                   AND table_name = 'notification_wsh' AND column_name = 'sender_id_wsh') THEN
        ALTER TABLE notification_wsh ADD COLUMN sender_id_wsh BIGINT NULL
            COMMENT '通知触发者用户ID，系统通知可为空' AFTER user_id_wsh;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = DATABASE()
                   AND table_name = 'business_hours_wsh' AND index_name = 'uk_merchant_day') THEN
        ALTER TABLE business_hours_wsh ADD UNIQUE KEY uk_merchant_day (merchant_id_wsh, day_of_week_wsh);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = DATABASE()
                   AND table_name = 'ai_chat_history_wsh' AND index_name = 'idx_aichat_user_session') THEN
        ALTER TABLE ai_chat_history_wsh ADD INDEX idx_aichat_user_session (user_id_wsh, session_id_wsh);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = DATABASE()
                   AND table_name = 'operation_log_wsh' AND index_name = 'idx_module') THEN
        ALTER TABLE operation_log_wsh ADD INDEX idx_module (module_wsh);
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = DATABASE()
               AND table_name = 'operation_log_wsh' AND index_name = 'idx_user') THEN
        ALTER TABLE operation_log_wsh RENAME INDEX idx_user TO idx_oplog_user;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = DATABASE()
               AND table_name = 'operation_log_wsh' AND index_name = 'idx_created') THEN
        ALTER TABLE operation_log_wsh RENAME INDEX idx_created TO idx_oplog_created;
    END IF;
END//
DELIMITER ;
CALL align_schema_20261230_wsh();
DROP PROCEDURE align_schema_20261230_wsh;

-- 统一字段含义和缺省值。既有寄养员状态、历史联系方式、订单、金额和时间均不回填。
ALTER TABLE keeper_wsh
    MODIFY COLUMN `status_wsh` TINYINT DEFAULT 0 COMMENT '0-待审核 1-可接单 2-已拒绝 3-离线 4-忙碌 5-已辞职 6-已解雇',
    MODIFY COLUMN `max_pets_wsh` INT COMMENT '申请时取门店默认上限，之后由所属商家按人调整';
ALTER TABLE payment_wsh
    MODIFY COLUMN `method_wsh` VARCHAR(20) DEFAULT 'balance' COMMENT 'wechat/alipay/balance',
    MODIFY COLUMN `purpose_wsh` VARCHAR(32) NOT NULL DEFAULT 'order' COMMENT 'order=订单支付';
ALTER TABLE withdrawal_wsh
    MODIFY COLUMN `status_wsh` VARCHAR(20) DEFAULT 'completed' COMMENT '站内演示提现';
ALTER TABLE coupon_template_wsh
    MODIFY COLUMN `type_wsh` VARCHAR(20) NOT NULL DEFAULT 'amount' COMMENT '满减券';
ALTER TABLE business_hours_wsh
    MODIFY COLUMN `day_of_week_wsh` INT NOT NULL COMMENT '星期几 1-7',
    MODIFY COLUMN `open_time_wsh` TIME COMMENT '营业开始时间',
    MODIFY COLUMN `close_time_wsh` TIME COMMENT '营业结束时间',
    MODIFY COLUMN `is_closed_wsh` TINYINT DEFAULT 0 COMMENT '是否休息';
ALTER TABLE ai_chat_history_wsh
    MODIFY COLUMN `user_id_wsh` BIGINT NOT NULL COMMENT '用户ID',
    MODIFY COLUMN `session_id_wsh` VARCHAR(64) NOT NULL COMMENT '会话ID',
    MODIFY COLUMN `role_wsh` VARCHAR(20) NOT NULL COMMENT '角色 user/assistant',
    MODIFY COLUMN `content_wsh` TEXT NOT NULL COMMENT '消息内容';
ALTER TABLE operation_log_wsh
    MODIFY COLUMN `username_wsh` VARCHAR(64) COMMENT '用户名',
    MODIFY COLUMN `module_wsh` VARCHAR(64) COMMENT '模块',
    MODIFY COLUMN `operation_wsh` VARCHAR(64) COMMENT '操作',
    MODIFY COLUMN `method_wsh` VARCHAR(16) COMMENT '请求方法',
    MODIFY COLUMN `ip_address_wsh` VARCHAR(64) COMMENT 'IP地址',
    MODIFY COLUMN `status_wsh` INT DEFAULT 1 COMMENT '状态',
    MODIFY COLUMN `error_msg_wsh` VARCHAR(2000) COMMENT '错误信息';
ALTER TABLE ticket_wsh
    MODIFY COLUMN `kind_wsh` VARCHAR(16) NOT NULL DEFAULT 'ticket' COMMENT '处理流程: ticket-普通工单 complaint-正式投诉',
    MODIFY COLUMN `category_wsh` VARCHAR(50) COMMENT '工单分类: appeal-订单申诉 other-其他 question-咨询 suggestion-建议 complaint-历史投诉工单',
    MODIFY COLUMN `status_wsh` VARCHAR(20) DEFAULT 'pending' COMMENT '状态: pending-待处理 processing-处理中 resolved-已解决 closed-已关闭 rejected-已驳回',
    MODIFY COLUMN `title_wsh` VARCHAR(200) COMMENT '工单标题',
    MODIFY COLUMN `result_wsh` TEXT COMMENT 'Process result';
ALTER TABLE ticket_message_wsh
    MODIFY COLUMN `ticket_id_wsh` BIGINT NOT NULL COMMENT '工单或投诉的内部主键',
    MODIFY COLUMN `user_id_wsh` BIGINT COMMENT '发送人ID',
    MODIFY COLUMN `content_wsh` TEXT COMMENT '消息内容',
    MODIFY COLUMN `is_read_wsh` TINYINT DEFAULT 0 COMMENT '是否已读 0-否 1-是',
    COMMENT = '工单与投诉留言';
ALTER TABLE user_wsh
    MODIFY COLUMN `address_wsh` VARCHAR(255) COMMENT '历史兼容，个人资料已停用',
    MODIFY COLUMN `latitude_wsh` DECIMAL(10, 6) COMMENT '历史兼容，个人资料已停用',
    MODIFY COLUMN `longitude_wsh` DECIMAL(10, 6) COMMENT '历史兼容，个人资料已停用';
ALTER TABLE address_wsh
    MODIFY COLUMN `name_wsh` VARCHAR(50) NOT NULL COMMENT '联系人',
    MODIFY COLUMN `phone_wsh` VARCHAR(20) NOT NULL COMMENT '联系电话',
    MODIFY COLUMN `address_wsh` VARCHAR(500) NOT NULL COMMENT '保留历史地址，新增联系人写空串',
    MODIFY COLUMN `detail_wsh` VARCHAR(500) DEFAULT '' COMMENT '历史地址补充信息，已停用',
    MODIFY COLUMN `label_wsh` VARCHAR(50) DEFAULT '' COMMENT '历史标签，已停用',
    MODIFY COLUMN `latitude_wsh` DECIMAL(10, 7) COMMENT '历史纬度，已停用',
    MODIFY COLUMN `longitude_wsh` DECIMAL(10, 7) COMMENT '历史经度，已停用',
    COMMENT = '预约联系人';
ALTER TABLE pet_order_wsh
    MODIFY COLUMN `keeper_id_wsh` BIGINT NULL COMMENT '负责人；NULL 表示待分配（支付后系统自动派单）',
    MODIFY COLUMN `end_date_wsh` DATE NOT NULL COMMENT '最后一个服务日期（含离店日，非排他边界）',
    MODIFY COLUMN `status_wsh` VARCHAR(20) DEFAULT 'pending' COMMENT 'pending/paid/confirmed/received/in_progress/completed/cancelled/refunding/refunded',
    MODIFY COLUMN `delivery_address_wsh` VARCHAR(500) COMMENT '宠物主送宠到店的门店地址快照',
    MODIFY COLUMN `delivery_time_wsh` DATETIME COMMENT '预约到店时间',
    MODIFY COLUMN `emergency_contact_name_wsh` VARCHAR(50) COMMENT '订单联系人',
    MODIFY COLUMN `emergency_contact_phone_wsh` VARCHAR(20) COMMENT '订单联系电话',
    MODIFY COLUMN `pickup_address_wsh` VARCHAR(500) COMMENT '宠物主到店接回的门店地址快照',
    MODIFY COLUMN `pickup_time_wsh` DATETIME COMMENT '预约到店接回时间',
    MODIFY COLUMN `pickup_code_wsh` VARCHAR(4) COMMENT '独立接走交接码，与送达码不同，字符串保留前导0',
    MODIFY COLUMN `checkout_confirmed_at_wsh` DATETIME NULL COMMENT '首次合法接走确认的服务端时间T，冻结后不修改';
