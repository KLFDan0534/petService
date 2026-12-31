-- 只读核对本机演示支付。执行当日应返回 8、8、7、2414.00、7、0。
-- 独立统计每张订单，避免同号、重复支付或重复入账被合计数掩盖。
WITH pending_wsh AS (
    SELECT r.id_wsh, r.order_id_wsh, r.order_no_wsh, r.amount_wsh,
           o.final_amount_wsh, o.status_wsh AS order_status_wsh,
           r.order_no_wsh REGEXP '^DEMO[0-9]{5}$' AS demo_wsh
    FROM refund_wsh r
    LEFT JOIN pet_order_wsh o ON o.id_wsh = r.order_id_wsh
        AND o.order_no_wsh = r.order_no_wsh AND o.deleted_wsh = 0
    WHERE r.status_wsh = 'pending' AND r.deleted_wsh = 0
), checked_wsh AS (
    SELECT r.*,
           (SELECT COUNT(*) FROM payment_wsh p
            WHERE p.order_id_wsh = r.order_id_wsh OR p.order_no_wsh = r.order_no_wsh) AS candidates_wsh,
           (SELECT COUNT(*) FROM payment_wsh p
            WHERE p.order_id_wsh = r.order_id_wsh AND p.order_no_wsh = r.order_no_wsh
              AND p.purpose_wsh = 'order' AND p.status_wsh = 'success' AND p.deleted_wsh = 0
              AND p.paid_at_wsh IS NOT NULL AND p.amount_wsh = r.final_amount_wsh
              AND p.amount_wsh = r.amount_wsh AND r.order_status_wsh = 'refunding') AS matched_wsh
    FROM pending_wsh r
), posted_wsh AS (
    SELECT c.id_wsh, COUNT(*) AS entries_wsh
    FROM checked_wsh c
    JOIN payment_wsh p ON p.order_id_wsh = c.order_id_wsh AND p.order_no_wsh = c.order_no_wsh
        AND p.pay_no_wsh = CONCAT('PAYDEMO', LPAD(c.order_id_wsh, 8, '0')) AND p.method_wsh = 'wechat'
    JOIN wallet_transaction_wsh t ON t.order_id_wsh = c.order_id_wsh
        AND t.business_type_wsh = 'payment' AND t.business_id_wsh = CAST(p.id_wsh AS CHAR)
        AND t.request_id_wsh = CONCAT('payment:', p.id_wsh, ':system')
    JOIN wallet_wsh w ON w.id_wsh = t.wallet_id_wsh AND w.user_id_wsh = 0 AND w.deleted_wsh = 0
    WHERE c.demo_wsh = 1 AND t.user_id_wsh = 0 AND t.type_wsh = 'payment' AND t.direction_wsh = 'in'
      AND t.status_wsh = 'success' AND t.deleted_wsh = 0 AND t.amount_wsh = p.amount_wsh
      AND t.balance_after_wsh - t.balance_before_wsh = t.amount_wsh
      AND t.frozen_after_wsh = t.frozen_before_wsh
      AND (SELECT COUNT(*) FROM wallet_transaction_wsh a WHERE a.order_id_wsh = c.order_id_wsh) = 1
    GROUP BY c.id_wsh
)
SELECT COUNT(*) AS pending_wsh,
       SUM(c.candidates_wsh = 1 AND c.matched_wsh = 1) AS paid_wsh,
       SUM(c.demo_wsh) AS demo_count_wsh,
       SUM(IF(c.demo_wsh, c.amount_wsh, 0)) AS demo_amount_wsh,
       SUM(IFNULL(p.entries_wsh, 0) = 1) AS demo_posted_wsh,
       SUM(c.candidates_wsh <> 1 OR c.matched_wsh <> 1
           OR (c.demo_wsh AND IFNULL(p.entries_wsh, 0) <> 1)) AS exceptions_wsh
FROM checked_wsh c LEFT JOIN posted_wsh p ON p.id_wsh = c.id_wsh;
