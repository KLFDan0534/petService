-- ============================================================
-- V20261209_001  订单负责人列可空 + 优惠券类型词表收敛
--
-- 背景（第一性原理）：
--   1. pet_order_wsh.keeper_id_wsh 在业务上「下单时必然为空」——
--      keeper 只在接单/指派时才赋值（OrderServiceImpl:870/879/941/949）。
--      仓库 schema.sql:165 已声明 BIGINT NULL，但生产库是 NOT NULL 且无默认值，
--      导致 INSERT 报 "Field 'keeper_id_wsh' doesn't have a default value"（500）。
--      根因：schema.sql 只挂给 docker-entrypoint-initdb.d，仅在空数据目录时执行一次，
--      此后仓库的表结构变更不会作用到生产库，缺少版本化迁移执行机制。
--
--   2. coupon_template_wsh.type_wsh 是自由 VARCHAR，代码只认 {amount, percent}
--      （CouponServiceImpl TYPE_AMOUNT / TYPE_PERCENT），生产数据却是 {fixed, rate, amount}。
--      两套词表并存且无 DB 约束，导致所有旧券在核销时报 Unsupported coupon type。
--      根因：词表迁移只改了代码、没迁数据，且列上没有枚举约束。
--
-- 执行前请备份：mysqldump pet_service
-- ============================================================

-- ---------- 1. 订单负责人列恢复可空（与 schema.sql:165 对齐）----------
ALTER TABLE `pet_order_wsh`
    MODIFY COLUMN `keeper_id_wsh` BIGINT NULL
    COMMENT '负责人；NULL 表示待分配（抢单/指派/超时自动分配）';

-- ---------- 2. 优惠券类型词表收敛 ----------
-- fixed  → amount  （满减）
-- rate   → percent （折扣）
UPDATE `coupon_template_wsh` SET `type_wsh` = 'amount'  WHERE `type_wsh` = 'fixed';
UPDATE `coupon_template_wsh` SET `type_wsh` = 'percent' WHERE `type_wsh` = 'rate';

-- ---------- 3. 修补「有类型无值」的坏数据 ----------
-- id 3 / 8「会员专属95折」：type 为折扣但 discount_rate_wsh 为 NULL，
-- 即便改名成 percent 也会在 normalizeRate 处再次失败。
-- 依据：同表 id 12「全场85折券」rate=0.85，故 95折 = 0.95；两张券均无门槛。
UPDATE `coupon_template_wsh`
   SET `discount_rate_wsh`   = 0.95,
       `discount_amount_wsh` = 0.00,
       `threshold_amount_wsh` = 0.00
 WHERE `type_wsh` = 'percent'
   AND `discount_rate_wsh` IS NULL
   AND `name_wsh` = '会员专属95折';

-- ---------- 4. 词表加约束，防止再次漂移 ----------
-- 迁移后表中只应存在 amount / percent 两种值。
-- 若未来新增券类型，必须同步改这里与 CouponServiceImpl 常量。
ALTER TABLE `coupon_template_wsh`
    MODIFY COLUMN `type_wsh` ENUM('amount','percent') NOT NULL
    COMMENT '券类型：amount=满减 percent=折扣';
