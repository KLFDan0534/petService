-- ============================================================================
-- 回滚 V20261125_001：删除 refund_wsh.reject_reason_wsh
--
-- 前置：确认没有代码再读写该列（回滚代码版本后再执行本脚本）。
-- 说明：删除列会一并丢失已填写的驳回原因，属不可恢复操作。
-- ============================================================================

SELECT '=== 0. 回滚前基线 ===' AS section;
SELECT COUNT(*) AS refund_rows FROM refund_wsh;
SELECT COUNT(*) AS rows_with_reject_reason FROM refund_wsh WHERE reject_reason_wsh IS NOT NULL;

-- 1. 删列（幂等：列不存在则跳过）
SET @s := (SELECT IF(COUNT(*) > 0,
  'ALTER TABLE refund_wsh DROP COLUMN reject_reason_wsh',
  'DO 0')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'refund_wsh'
    AND COLUMN_NAME = 'reject_reason_wsh');
PREPARE stmt FROM @s;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 后置校验
SELECT '=== 2. 后置校验 ===' AS section;
SELECT COUNT(*) AS col_left
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'refund_wsh'
  AND COLUMN_NAME = 'reject_reason_wsh';        -- 期望 0
