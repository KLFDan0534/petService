-- ============================================================================
-- 迁移 V20261229_002：keeper_wsh.price_per_day_wsh 改为可空（历史兼容字段）
-- 目标库：pet_service
--
-- 背景：
--   keeper_wsh.price_per_day_wsh 是旧的看护者个人日薪字段；现行业务按服务定价
--   （pet_service_wsh.price_wsh），Keeper 实体与 POST /api/keepers 均不写该列。
--   实库该列为 DECIMAL(10,2) NOT NULL 且无默认值，MyBatis-Plus insert 省略该列时
--   触发 MySQL 1364，导致 POST /api/keepers 返回 500。
--
-- 处理：
--   将列改为可空、默认 NULL，保留既有历史数据，不删列。新库（schema.sql）本就没有
--   该列，脚本检测到列不存在时跳过。
--
-- 回滚：V20261229_002__rollback.sql
-- ============================================================================

SELECT '=== 0. 前置基线 ===' AS section;
SELECT COUNT(*) AS keeper_rows FROM keeper_wsh;
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'keeper_wsh'
  AND COLUMN_NAME = 'price_per_day_wsh';

-- ---------------------------------------------------------------------------
-- 1. 放宽约束（幂等：列不存在则跳过）
-- ---------------------------------------------------------------------------
SET @s := (SELECT IF(COUNT(*) > 0,
  'ALTER TABLE keeper_wsh MODIFY COLUMN price_per_day_wsh DECIMAL(10,2) NULL DEFAULT NULL COMMENT ''历史兼容字段：看护者日薪，不参与计价''',
  'DO 0')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'keeper_wsh'
    AND COLUMN_NAME = 'price_per_day_wsh');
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
  AND TABLE_NAME = 'keeper_wsh'
  AND COLUMN_NAME = 'price_per_day_wsh';        -- 期望 decimal(10,2) / YES / NULL

SELECT COUNT(*) AS keeper_rows_after FROM keeper_wsh;   -- 必须与步骤 0 一致
SELECT COUNT(*) AS price_values_kept FROM keeper_wsh WHERE price_per_day_wsh IS NOT NULL;
