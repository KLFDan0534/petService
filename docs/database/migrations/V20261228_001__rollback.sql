-- 回滚 V20261228_001：恢复列注释
ALTER TABLE `pet_order_wsh`
    MODIFY COLUMN `keeper_id_wsh` BIGINT NULL
    COMMENT '负责人；NULL 表示待分配（抢单/指派/超时自动分配）';
