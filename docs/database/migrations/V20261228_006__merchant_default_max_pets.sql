-- 商家默认接待容量：新加入的寄养员默认继承商家的 default_max_pets_wsh，
-- 商家可在人员管理中按寄养员单独覆盖 keeper_wsh.max_pets_wsh。
ALTER TABLE `merchant_wsh`
    ADD COLUMN `default_max_pets_wsh` INT NOT NULL DEFAULT 10
        COMMENT '新加入寄养员默认最大接待宠物数';
