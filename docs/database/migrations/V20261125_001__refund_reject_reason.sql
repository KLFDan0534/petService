-- ============================================================================
-- 迁移 V20261125_001：refund_wsh 增加「驳回原因」列 reject_reason_wsh
-- 目标库：pet_service
--
-- 背景：
--   管理端驳回退款时只能点一个「拒绝」，既不收集理由，也无处存储，
--   用户侧只能看到「未通过审核」，无法知道为什么被拒，客服也无从追溯。
--   本次补一列 VARCHAR(500)（与 reason_wsh 的口径一致），由管理端填写，
--   驳回时同步写一条站内信告知用户。
--
-- 影响面：
--   仅新增可空列，不改任何既有列与数据；历史已驳回的退款单该列为 NULL，
--   前端按「商家未填写原因」降级展示。
--
-- 回滚：V20261125_001__rollback.sql
-- 执行记录：V20261125_001__execution-log.md
-- ============================================================================

SELECT '=== 0. 前置基线 ===' AS section;
SELECT COUNT(*) AS refund_rows FROM refund_wsh;
SELECT status_wsh, COUNT(*) AS cnt FROM refund_wsh GROUP BY status_wsh ORDER BY cnt DESC;

-- ---------------------------------------------------------------------------
-- 1. 加列（幂等：列已存在则跳过）
-- ---------------------------------------------------------------------------
SET @s := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE refund_wsh ADD COLUMN reject_reason_wsh VARCHAR(500) NULL COMMENT ''驳回原因（管理端填写，驳回时随站内信告知用户）'' AFTER reason_wsh',
  'DO 0')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'refund_wsh'
    AND COLUMN_NAME = 'reject_reason_wsh');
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
  AND COLUMN_NAME = 'reject_reason_wsh';        -- 期望 varchar(500) / YES / NULL

SELECT COUNT(*) AS refund_rows_after FROM refund_wsh;   -- 必须与步骤 0 一致
