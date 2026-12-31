-- 商家级开关：是否要求寄养员打卡后才能接单
-- 1 = 要求打卡（默认）  0 = 不打卡也可接单
ALTER TABLE `merchant_wsh`
    ADD COLUMN `attendance_required_wsh` TINYINT NOT NULL DEFAULT 1
        COMMENT '是否要求打卡后才能接单: 0-关闭 1-开启';
