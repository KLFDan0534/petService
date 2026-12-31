-- ============================================================================
-- 迁移 V20261229_001：refund_wsh 增加「商家拒绝理由」列 merchant_reason_wsh
-- 目标库：pet_service
--
-- 背景：
--   宠物已接收/服务中的订单申请退款需由平台管理员审核；商家后台可查看用户
--   退款原因并上报拒绝理由，供管理员审核时参考。新增可空列保存该理由，
--   不改变退款状态机与既有字段语义。
--
-- 影响面：
--   仅新增可空列，不改任何既有列与数据；历史退款单该列为 NULL。
--
-- 回滚：V20261229_001__rollback.sql
-- ============================================================================

SELECT '=== 0. 前置基线 ===' AS section;
SELECT COUNT(*) AS refund_rows FROM refund_wsh;
SELECT status_wsh, COUNT(*) AS cnt FROM refund_wsh GROUP BY status_wsh ORDER BY cnt DESC;

-- ---------------------------------------------------------------------------
-- 1. 加列（幂等：列已存在则跳过）
-- ---------------------------------------------------------------------------
SET @s := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE refund_wsh ADD COLUMN merchant_reason_wsh VARCHAR(500) NULL COMMENT ''商家拒绝理由（商家后台上报，管理员审核时查看）'' AFTER reject_reason_wsh',
  'DO 0')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'refund_wsh'
    AND COLUMN_NAME = 'merchant_reason_wsh');
PREPARE stmt FROM @s;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 2. 后置校验
-- ---------------------------------------------------------------------------
SELECT '=== 2. 后置校验 ===' AS section;
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'refund_wsh'
  AND COLUMN_NAME = 'merchant_reason_wsh';        -- 期望 varchar(500) / YES / NULL

SELECT COUNT(*) AS refund_rows_after FROM refund_wsh;   -- 必须与步骤 0 一致
