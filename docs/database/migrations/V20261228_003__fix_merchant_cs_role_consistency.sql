-- ============================================================
-- V20261228_003  订正商家客服身份数据：角色与 approved 关系保持一致
--
-- 背景（第一性原理）：
--   商家客服身份 = merchant_customer_service_wsh(approved) + user_role_wsh(CUSTOMER_SERVICE)。
--   审批通过时授予角色、无任何 approved 关系时回收角色；禁用/删除账号不应持有客服身份。
--   现状存在三类漂移：
--     1) 有 approved 关系但缺 CUSTOMER_SERVICE 角色
--     2) 禁用账号仍持有 approved 关系与角色
--     3) 无 approved 关系却仍挂角色（由第 2 步终止后回收）
--   本脚本只改数据，不改表结构；可重复执行。
--
-- 执行前请备份：mysqldump pet_service
-- ============================================================

SELECT '=== 0. 基线 ===' AS section;
SELECT ur.user_id_wsh, u.username_wsh, u.status_wsh, u.deleted_wsh, r.code_wsh
FROM user_role_wsh ur
JOIN role_wsh r ON r.id_wsh = ur.role_id_wsh
JOIN user_wsh u ON u.id_wsh = ur.user_id_wsh
WHERE r.code_wsh = 'CUSTOMER_SERVICE' AND ur.deleted_wsh = 0;

-- 1. 禁用/删除账号的 approved 客服关系 → terminated
UPDATE merchant_customer_service_wsh mcs
JOIN user_wsh u ON u.id_wsh = mcs.user_id_wsh
SET mcs.status_wsh = 'terminated', mcs.updated_at_wsh = NOW()
WHERE mcs.status_wsh = 'approved' AND mcs.deleted_wsh = 0
  AND (u.deleted_wsh = 1 OR u.status_wsh <> 1);

-- 2. 不再有任何 approved 关系的用户，回收 CUSTOMER_SERVICE 角色（逻辑删除）
UPDATE user_role_wsh ur
JOIN role_wsh r ON r.id_wsh = ur.role_id_wsh
SET ur.deleted_wsh = 1
WHERE r.code_wsh = 'CUSTOMER_SERVICE' AND ur.deleted_wsh = 0
  AND NOT EXISTS (
    SELECT 1 FROM merchant_customer_service_wsh mcs
    WHERE mcs.user_id_wsh = ur.user_id_wsh
      AND mcs.status_wsh = 'approved' AND mcs.deleted_wsh = 0
  );

-- 3. 有 approved 关系且账号有效的用户，补授 CUSTOMER_SERVICE 角色（幂等）
INSERT INTO user_role_wsh (user_id_wsh, role_id_wsh, deleted_wsh)
SELECT DISTINCT mcs.user_id_wsh, r.id_wsh, 0
FROM merchant_customer_service_wsh mcs
JOIN role_wsh r ON r.code_wsh = 'CUSTOMER_SERVICE'
JOIN user_wsh u ON u.id_wsh = mcs.user_id_wsh AND u.deleted_wsh = 0 AND u.status_wsh = 1
WHERE mcs.status_wsh = 'approved' AND mcs.deleted_wsh = 0
ON DUPLICATE KEY UPDATE deleted_wsh = 0;

SELECT '=== 4. 后置校验（三项应均为 0）===' AS section;
SELECT 'approved_without_role' AS check_name, COUNT(*) AS violations FROM (
  SELECT DISTINCT mcs.user_id_wsh
  FROM merchant_customer_service_wsh mcs
  JOIN user_wsh u ON u.id_wsh = mcs.user_id_wsh AND u.deleted_wsh = 0 AND u.status_wsh = 1
  WHERE mcs.status_wsh = 'approved' AND mcs.deleted_wsh = 0
    AND NOT EXISTS (
      SELECT 1 FROM user_role_wsh ur JOIN role_wsh r ON r.id_wsh = ur.role_id_wsh
      WHERE ur.user_id_wsh = mcs.user_id_wsh AND r.code_wsh = 'CUSTOMER_SERVICE' AND ur.deleted_wsh = 0
    )
) t;
SELECT 'role_without_approved' AS check_name, COUNT(*) AS violations
FROM user_role_wsh ur
JOIN role_wsh r ON r.id_wsh = ur.role_id_wsh
WHERE r.code_wsh = 'CUSTOMER_SERVICE' AND ur.deleted_wsh = 0
  AND NOT EXISTS (
    SELECT 1 FROM merchant_customer_service_wsh mcs
    WHERE mcs.user_id_wsh = ur.user_id_wsh AND mcs.status_wsh = 'approved' AND mcs.deleted_wsh = 0
  );
SELECT 'inactive_user_with_approved' AS check_name, COUNT(*) AS violations
FROM merchant_customer_service_wsh mcs
JOIN user_wsh u ON u.id_wsh = mcs.user_id_wsh
WHERE mcs.status_wsh = 'approved' AND mcs.deleted_wsh = 0
  AND (u.deleted_wsh = 1 OR u.status_wsh <> 1);
