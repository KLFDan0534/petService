-- 会员订单功能下线（2026-12-28）
-- 会员开通/续费改为 POST /api/membership/purchase 余额直付，不再生成会员订单记录。
-- 执行前先备份：mysqldump pet_service membership_order_wsh > membership_order_wsh_20261228.sql
-- 本脚本不可整体回滚，回滚见 V20261228_004__rollback.sql（含建表与历史数据恢复）。

-- 1. 删除会员订单表（含全部历史会员订单记录）
DROP TABLE IF EXISTS `membership_order_wsh`;

-- 2. 会员表上的“最近一次会员订单ID”已无订单可指向，一并删除
ALTER TABLE `user_membership_wsh` DROP COLUMN `last_order_id_wsh`;

-- 3. 遗留表 membership_event_wsh（当前代码未引用）里指向会员订单的关联置空
UPDATE `membership_event_wsh` SET `membership_order_id_wsh` = NULL WHERE `membership_order_id_wsh` IS NOT NULL;
