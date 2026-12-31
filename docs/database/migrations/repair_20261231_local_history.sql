-- 仅限 2026-12-31 本机已备份、停写并核对过的旧学习库。不要加入初始化或通用迁移。
-- 用独立 mysql --batch 连接执行，禁止 --force。任何检查失败须断开回滚，不得跳过。
SET TRANSACTION ISOLATION LEVEL SERIALIZABLE;
START TRANSACTION;
CREATE TEMPORARY TABLE verified_wsh (ok_wsh TINYINT NOT NULL CHECK (ok_wsh = 1));
INSERT INTO verified_wsh SELECT DATABASE() = 'pet_service'
    AND (SELECT COUNT(*) FROM refund_wsh WHERE status_wsh = 'approved') = 9
    AND (SELECT COUNT(*) FROM withdrawal_wsh WHERE status_wsh = 'pending') = 6
    AND (SELECT COUNT(*) FROM ticket_wsh) = 6000
    AND (SELECT COUNT(*) FROM ticket_message_wsh) = 24000;

-- 无支付、流水、用券或履约证据的过期订单。不可调用真实退款或伪造入账。
CREATE TEMPORARY TABLE unpaid_wsh AS
SELECT r.id_wsh, r.order_id_wsh
FROM refund_wsh r JOIN pet_order_wsh o ON o.id_wsh = r.order_id_wsh AND o.order_no_wsh = r.order_no_wsh
WHERE r.deleted_wsh = 0 AND r.status_wsh = 'approved' AND r.updated_at_wsh < '2026-12-01'
  AND r.order_status_before_refund_wsh = 'paid' AND r.amount_wsh = o.final_amount_wsh AND r.amount_wsh > 0
  AND o.deleted_wsh = 0 AND o.status_wsh = 'refunding' AND o.end_date_wsh < '2026-12-31'
  AND o.received_at_wsh IS NULL AND o.delivered_at_wsh IS NULL AND o.started_at_wsh IS NULL
  AND o.checkout_confirmed_at_wsh IS NULL AND o.completed_at_wsh IS NULL AND o.coupon_id_wsh IS NULL
  AND NOT EXISTS (SELECT 1 FROM payment_wsh WHERE order_id_wsh = o.id_wsh OR order_no_wsh = o.order_no_wsh)
  AND NOT EXISTS (SELECT 1 FROM refund_wsh WHERE order_id_wsh = o.id_wsh AND id_wsh <> r.id_wsh)
  AND NOT EXISTS (SELECT 1 FROM care_record_wsh WHERE order_id_wsh = o.id_wsh)
  AND NOT EXISTS (SELECT 1 FROM user_coupon_wsh WHERE order_id_wsh = o.id_wsh)
  AND NOT EXISTS (SELECT 1 FROM coupon_usage_wsh WHERE order_id_wsh = o.id_wsh)
  AND NOT EXISTS (SELECT 1 FROM wallet_transaction_wsh
      WHERE order_id_wsh = o.id_wsh OR (business_type_wsh = 'refund' AND business_id_wsh = CAST(r.id_wsh AS CHAR))
         OR SUBSTRING_INDEX(request_id_wsh, ':', 3) = CONCAT('refund:complete:', r.id_wsh)
         OR (user_id_wsh = o.owner_id_wsh AND ABS(amount_wsh) = r.amount_wsh));
INSERT INTO verified_wsh SELECT COUNT(*) = 9 AND COUNT(DISTINCT order_id_wsh) = 9 FROM unpaid_wsh;

-- 旧版含手续费的申请没有扣款、冻结或相应流水。现行提现在同一事务记账，手续费为零。
DELETE w FROM withdrawal_wsh w JOIN wallet_wsh b ON b.user_id_wsh = w.user_id_wsh
WHERE w.status_wsh = 'pending' AND w.deleted_wsh = 0 AND w.updated_at_wsh < '2026-12-01'
  AND b.deleted_wsh = 0 AND b.frozen_amount_wsh = 0 AND w.fee_wsh > 0
  AND w.actual_amount_wsh + w.fee_wsh = w.amount_wsh
  AND NOT EXISTS (SELECT 1 FROM wallet_transaction_wsh
      WHERE (business_type_wsh LIKE '%withdraw%' AND business_id_wsh = CAST(w.id_wsh AS CHAR))
         OR request_id_wsh = CONCAT('withdraw:', w.id_wsh)
         OR (user_id_wsh = w.user_id_wsh AND (ABS(amount_wsh) IN (w.amount_wsh, w.actual_amount_wsh)
             OR ABS(TIMESTAMPDIFF(SECOND, created_at_wsh, w.created_at_wsh)) < 3600)));
INSERT INTO verified_wsh VALUES (ROW_COUNT() = 6);

UPDATE pet_order_wsh o JOIN unpaid_wsh u ON u.order_id_wsh = o.id_wsh
SET o.status_wsh = 'cancelled' WHERE o.status_wsh = 'refunding';
INSERT INTO verified_wsh VALUES (ROW_COUNT() = 9);
DELETE r FROM refund_wsh r JOIN unpaid_wsh u ON u.id_wsh = r.id_wsh WHERE r.status_wsh = 'approved';
INSERT INTO verified_wsh VALUES (ROW_COUNT() = 9);

-- 合表前演示程序把模板序号写成了订单 ID。原投诉公开编号与留言主键不变。
UPDATE ticket_wsh k LEFT JOIN pet_order_wsh o ON k.order_id_wsh = o.id_wsh
SET k.order_id_wsh = NULL, k.updated_at_wsh = k.updated_at_wsh
WHERE k.order_id_wsh BETWEEN 1 AND 3000 AND (o.id_wsh IS NULL OR k.user_id_wsh <> o.owner_id_wsh)
  AND k.deleted_wsh = 0 AND k.target_id_wsh IS NULL AND k.target_type_wsh IS NULL AND k.images_wsh IS NULL
  AND CAST(REGEXP_SUBSTR(k.content_wsh, '[0-9]+') AS UNSIGNED) = k.order_id_wsh
  AND CAST(REGEXP_SUBSTR(k.title_wsh, '[0-9]+') AS UNSIGNED) = k.order_id_wsh
  AND ((k.kind_wsh = 'ticket' AND k.id_wsh = k.order_id_wsh + 1084 AND k.legacy_complaint_id_wsh IS NULL)
    OR (k.kind_wsh = 'complaint' AND k.id_wsh = k.order_id_wsh + 5274 AND k.legacy_complaint_id_wsh = k.order_id_wsh + 1190));
INSERT INTO verified_wsh VALUES (ROW_COUNT() = 6000);
COMMIT;
