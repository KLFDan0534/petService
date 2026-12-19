-- 用 MySQL 客户端选中旧库后执行。先备份并停写，DDL 会隐式提交。
-- 请在旧版处理待审核提现、冻结余额、晚接补费、未结补贴和仍有效的折扣券。
-- 本脚本不结算资金、不补发用户券、不删除历史表或列。
SELECT COUNT(*) AS open_withdrawals FROM withdrawal_wsh WHERE status_wsh IN ('pending','approved');
SELECT COUNT(*) AS frozen_wallets FROM wallet_wsh WHERE frozen_amount_wsh > 0;
SELECT COUNT(*) AS open_overtime FROM payment_wsh WHERE purpose_wsh = 'night_overtime' AND status_wsh = 'pending';
SELECT COUNT(*) AS percent_coupons FROM user_coupon_wsh u JOIN coupon_template_wsh t ON t.id_wsh = u.template_id_wsh
 WHERE t.type_wsh = 'percent' AND u.status_wsh IN ('available','locked') AND u.deleted_wsh = 0;

DELIMITER $$
DROP PROCEDURE IF EXISTS migrate_pet_20261219$$
CREATE PROCEDURE migrate_pet_20261219()
BEGIN
    DECLARE gift_id BIGINT;
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
               AND table_name = 'pet_order_wsh' AND column_name = 'platform_subsidy_wsh') THEN
        SELECT COUNT(*) AS open_subsidies FROM pet_order_wsh WHERE platform_subsidy_wsh > 0
          AND status_wsh NOT IN ('completed','cancelled','refunded');
    END IF;

    -- 如有重复评分，交给管理员核对，绝不自动删历史评价。
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = DATABASE()
                   AND table_name = 'rating_wsh' AND index_name = 'uk_rating_order_user_type') THEN
        ALTER TABLE rating_wsh ADD UNIQUE KEY uk_rating_order_user_type (order_id_wsh, user_id_wsh, target_type_wsh);
    END IF;

    -- 旧安装包未包含的实体字段，已经单独迁移过的库跳过。
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
                   AND table_name = 'user_wsh' AND column_name = 'reject_reason_wsh') THEN
        ALTER TABLE user_wsh ADD COLUMN reject_reason_wsh VARCHAR(500) AFTER real_name_status_wsh;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
                   AND table_name = 'refund_wsh' AND column_name = 'reject_reason_wsh') THEN
        ALTER TABLE refund_wsh ADD COLUMN reject_reason_wsh VARCHAR(500) AFTER reason_wsh;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
                   AND table_name = 'file_record_wsh' AND column_name = 'purpose_wsh') THEN
        ALTER TABLE file_record_wsh ADD COLUMN purpose_wsh VARCHAR(50) AFTER content_type_wsh;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
                   AND table_name = 'file_record_wsh' AND column_name = 'merchant_id_wsh') THEN
        ALTER TABLE file_record_wsh ADD COLUMN merchant_id_wsh BIGINT AFTER purpose_wsh;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
                   AND table_name = 'member_plan_wsh' AND column_name = 'coupon_template_id_wsh') THEN
        ALTER TABLE member_plan_wsh ADD COLUMN coupon_template_id_wsh BIGINT AFTER duration_days_wsh;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
                   AND table_name = 'member_plan_wsh' AND column_name = 'coupon_count_wsh') THEN
        ALTER TABLE member_plan_wsh ADD COLUMN coupon_count_wsh TINYINT NOT NULL DEFAULT 1 AFTER coupon_template_id_wsh;
    END IF;
    IF EXISTS (SELECT 1 FROM member_plan_wsh WHERE coupon_template_id_wsh IS NULL) THEN
        SELECT MIN(id_wsh) INTO gift_id FROM coupon_template_wsh
         WHERE name_wsh = '会员满减券' AND scope_type_wsh = 'membership' AND type_wsh = 'amount'
           AND threshold_amount_wsh = 100 AND discount_amount_wsh = 10 AND total_quantity_wsh = 0
           AND status_wsh = 1 AND deleted_wsh = 0 AND NOW() BETWEEN valid_from_wsh AND valid_to_wsh;
        IF gift_id IS NULL THEN
            INSERT INTO coupon_template_wsh (name_wsh, type_wsh, threshold_amount_wsh, discount_amount_wsh,
                total_quantity_wsh, issued_quantity_wsh, per_user_limit_wsh, valid_from_wsh, valid_to_wsh, scope_type_wsh)
            VALUES ('会员满减券', 'amount', 100, 10, 0, 0, 2, '2020-01-01', '2099-12-31', 'membership');
            SET gift_id = LAST_INSERT_ID();
        END IF;
        UPDATE member_plan_wsh SET coupon_template_id_wsh = gift_id WHERE coupon_template_id_wsh IS NULL;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
               AND table_name = 'member_plan_wsh' AND column_name = 'coupon_template_id_wsh' AND is_nullable = 'YES') THEN
        ALTER TABLE member_plan_wsh MODIFY coupon_template_id_wsh BIGINT NOT NULL;
    END IF;

    -- 取消后返还的券可用于新订单，同一订单仍只能核销一次。
    IF EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = DATABASE()
               AND table_name = 'coupon_usage_wsh' AND index_name = 'uk_coupon_usage_user_coupon'
               GROUP BY index_name HAVING COUNT(*) = 1) THEN
        ALTER TABLE coupon_usage_wsh DROP INDEX uk_coupon_usage_user_coupon,
            ADD UNIQUE KEY uk_coupon_usage_user_coupon (user_coupon_id_wsh, order_id_wsh);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = DATABASE()
                   AND table_name = 'pet_order_wsh' AND index_name = 'idx_order_pet_status') THEN
        ALTER TABLE pet_order_wsh ADD INDEX idx_order_pet_status (pet_id_wsh, status_wsh);
    END IF;
END$$
CALL migrate_pet_20261219()$$
DROP PROCEDURE migrate_pet_20261219$$
DELIMITER ;
