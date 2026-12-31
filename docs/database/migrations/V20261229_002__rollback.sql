-- ============================================================================
-- 回滚 V20261229_002：恢复 keeper_wsh.price_per_day_wsh 为 NOT NULL 无默认
--
-- 前置：确认已回滚到不依赖该列可空的旧代码（旧代码插入时会写该列）。
-- 说明：若存在 NULL 值，先回填 0.00 再恢复 NOT NULL；列不存在则跳过。
-- ============================================================================

SELECT '=== 0. 回滚前基线 ===' AS section;
SELECT COUNT(*) AS keeper_rows,
       SUM(price_per_day_wsh IS NULL) AS null_price_rows
FROM keeper_wsh;

-- 1. 回填 NULL（幂等）
SET @s := (SELECT IF(COUNT(*) > 0,
  'UPDATE keeper_wsh SET price_per_day_wsh = 0.00 WHERE price_per_day_wsh IS NULL',
  'DO 0')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'keeper_wsh'
    AND COLUMN_NAME = 'price_per_day_wsh');
PREPARE stmt FROM @s;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 恢复 NOT NULL 无默认（幂等：列不存在则跳过）
SET @s := (SELECT IF(COUNT(*) > 0,
  'ALTER TABLE keeper_wsh MODIFY COLUMN price_per_day_wsh DECIMAL(10,2) NOT NULL',
  'DO 0')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'keeper_wsh'
    AND COLUMN_NAME = 'price_per_day_wsh');
PREPARE stmt FROM @s;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 后置校验
SELECT '=== 3. 后置校验 ===' AS section;
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'keeper_wsh'
  AND COLUMN_NAME = 'price_per_day_wsh';        -- 期望 decimal(10,2) / NO / NULL
SELECT COUNT(*) AS null_price_rows_after FROM keeper_wsh WHERE price_per_day_wsh IS NULL;  -- 期望 0
