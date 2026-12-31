SET @demo_password_hash = '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy';

-- 仅限空的本地演示库。五类角色由 schema.sql 创建。

INSERT IGNORE INTO `user_wsh` (`id_wsh`, `username_wsh`, `password_wsh`, `nickname_wsh`, `phone_wsh`, `email_wsh`, `status_wsh`) VALUES
(1, 'admin', @demo_password_hash, 'Admin', '13800000001', 'admin@pet.com', 1),
(2, 'owner', @demo_password_hash, '宠物主人', '13800000002', 'owner@pet.com', 1),
(3, 'merchant1', @demo_password_hash, '商家小王', '13800000003', 'merchant1@pet.com', 1),
(4, 'keeper1', @demo_password_hash, '李阿姨', '13800000004', 'keeper1@pet.com', 1),
(5, 'keeper2', @demo_password_hash, '张叔叔', NULL, NULL, 1),
(6, 'keeper3', @demo_password_hash, '王姐', NULL, NULL, 1),
(7, 'support1', @demo_password_hash, '阳光宠物中心客服', NULL, NULL, 1);
SET @demo_password_hash = NULL;

-- 按角色编码关联，避免依赖角色表的自增顺序。
INSERT IGNORE INTO user_role_wsh (user_id_wsh, role_id_wsh)
SELECT u.id_wsh, r.id_wsh
FROM user_wsh u
JOIN role_wsh r ON r.code_wsh = CASE u.id_wsh
    WHEN 1 THEN 'ADMIN' WHEN 2 THEN 'OWNER' WHEN 3 THEN 'MERCHANT'
    WHEN 7 THEN 'CUSTOMER_SERVICE' ELSE 'KEEPER' END
WHERE u.id_wsh BETWEEN 1 AND 7;

INSERT IGNORE INTO `category_wsh` (`id_wsh`, `name_wsh`, `parent_id_wsh`, `sort_order_wsh`) VALUES
(1, '狗', 0, 1),
(2, '猫', 0, 2),
(3, '鸟类', 0, 3),
(4, '爬宠', 0, 4),
(5, '泰迪', 1, 1),
(6, '金毛', 1, 2),
(7, '柯基', 1, 3),
(8, '拉布拉多', 1, 4);

INSERT IGNORE INTO `pet_wsh` (`id_wsh`, `owner_id_wsh`, `name_wsh`, `type_wsh`, `breed_wsh`, `age_wsh`, `weight_wsh`, `gender_wsh`, `sterilized_wsh`, `vaccinated_wsh`, `description_wsh`, `allergies_wsh`, `habits_wsh`) VALUES
(1, 2, '旺财', '狗', '金毛', 3, 28.50, 1, 1, 1, '温顺的金毛犬', '无', '喜欢散步和玩球'),
(2, 2, '咪咪', '猫', '布偶', 2, 4.50, 0, 1, 1, '安静的小公主', '海鲜', '喜欢在高处休息');

INSERT IGNORE INTO `merchant_wsh` (`id_wsh`, `user_id_wsh`, `name_wsh`, `phone_wsh`, `address_wsh`, `latitude_wsh`, `longitude_wsh`, `description_wsh`, `rating_wsh`, `status_wsh`, `store_mode_wsh`, `store_status_wsh`) VALUES
(1, 3, '阳光宠物中心', '021-12345678', '上海市浦东新区', 31.2304, 121.4737, '专业宠物寄养服务', 4.80, 1, 1, 1);

INSERT IGNORE INTO `keeper_wsh` (`id_wsh`, `merchant_id_wsh`, `user_id_wsh`, `name_wsh`, `phone_wsh`, `experience_years_wsh`, `rating_wsh`, `completion_rate_wsh`, `complaint_rate_wsh`, `max_pets_wsh`, `current_pets_wsh`, `status_wsh`) VALUES
(1, 1, 4, '李阿姨', '13800000004', 5, 4.90, 100.00, 0.00, 5, 1, 1),
(2, 1, 5, '张叔叔', '13800000005', 3, 4.70, 98.50, 1.50, 4, 0, 1),
(3, 1, 6, '王姐', '13800000006', 2, 4.50, 95.00, 2.00, 3, 0, 1);

-- 资质供本地接单演示使用。考勤由看护者登录后实际打卡。
INSERT IGNORE INTO qualification_wsh
    (id_wsh, owner_type_wsh, owner_id_wsh, user_id_wsh, qual_type_wsh, title_wsh, status_wsh, reviewer_id_wsh)
VALUES (1, 'keeper', 1, 4, 'other', '演示看护资质', 'approved', 1),
       (2, 'keeper', 2, 5, 'other', '演示看护资质', 'approved', 1),
       (3, 'keeper', 3, 6, 'other', '演示看护资质', 'approved', 1);

INSERT IGNORE INTO merchant_customer_service_wsh (merchant_id_wsh, user_id_wsh, status_wsh, reviewer_id_wsh, reviewed_at_wsh)
VALUES (1, 7, 'approved', 3, NOW());

-- Service Categories
INSERT IGNORE INTO `service_category_wsh` (`id_wsh`, `parent_id_wsh`, `name_wsh`, `code_wsh`, `sort_wsh`, `status_wsh`) VALUES
-- Level 1
(1, NULL, '寄养服务', 'BOARDING', 1, 1),
(2, NULL, '美容护理', 'GROOMING', 2, 1),
(3, NULL, '训练服务', 'TRAINING', 3, 1),
(4, NULL, '遛宠服务', 'WALK', 4, 1),
(5, NULL, '医疗保健', 'MEDICAL', 5, 1),
-- Level 2 - 寄养服务
(11, 1, '标准寄养', 'BOARDING_STANDARD', 1, 1),
(12, 1, '豪华寄养', 'BOARDING_VIP', 2, 1),
(13, 1, '日间寄养', 'BOARDING_DAYCARE', 3, 1),
-- Level 2 - 美容护理
(21, 2, '基础美容', 'GROOMING_BASIC', 1, 1),
(22, 2, '全效美容', 'GROOMING_FULL', 2, 1),
(23, 2, 'SPA护理', 'GROOMING_SPA', 3, 1),
-- Level 2 - 训练服务
(31, 3, '基础训练', 'TRAINING_BASIC', 1, 1),
(32, 3, '进阶训练', 'TRAINING_ADVANCED', 2, 1),
(33, 3, '行为矫正', 'TRAINING_BEHAVIOR', 3, 1),
-- Level 2 - 遛宠服务
(41, 4, '标准遛弯', 'WALK_STANDARD', 1, 1),
(42, 4, '长时间遛弯', 'WALK_EXTENDED', 2, 1),
-- Level 2 - 医疗保健
(51, 5, '常规体检', 'MEDICAL_CHECKUP', 1, 1),
(52, 5, '疫苗接种', 'MEDICAL_VACCINE', 2, 1),
(53, 5, '驱虫护理', 'MEDICAL_DEWORM', 3, 1),
(54, 5, '术后护理', 'MEDICAL_POSTOP', 4, 1);

INSERT IGNORE INTO `pet_service_wsh` (`id_wsh`, `merchant_id_wsh`, `name_wsh`, `type_wsh`, `category_id_wsh`, `description_wsh`, `price_wsh`, `unit_wsh`, `duration_minutes_wsh`, `booking_mode_wsh`, `images_wsh`, `status_wsh`) VALUES
(1, 1, '标准寄养', 'BOARDING_STANDARD', 11, '舒适安全的标准宠物寄养服务，含每日遛宠、定时喂食、宠物活动区，让您的爱宠享受温馨的寄养体验', 150.00, 'night', 1440, 'interval', 'http://localhost/minio/pet-service/services/8b02b8b7-1e23-443c-a197-95e5a7b96e43.jpg,http://localhost/minio/pet-service/services/8d4c3524-e21b-4d47-9370-00e0a12c4ede.jpg', 1),
(2, 1, '豪华寄养', 'BOARDING_VIP', 12, '豪华独立套房寄养，24小时专人看护、定制饮食计划、每日健康报告、专属游乐时间，尊享五星级宠物酒店体验', 250.00, 'night', 1440, 'interval', 'http://localhost/minio/pet-service/services/ae3332f4-abfe-4a0e-9867-e15c89168e23.jpg,http://localhost/minio/pet-service/services/a126c08d-42af-45b7-a895-c40336717da2.jpg', 1),
(3, 1, '基础美容', 'GROOMING_BASIC', 21, '专业宠物美容护理，含洗澡、剪毛、修甲、清洁耳朵、牙齿护理，使用进口宠物专用护理产品', 120.00, 'session', 60, 'slot', 'http://localhost/minio/pet-service/services/f077e18f-2e7b-46ec-ae46-7ed020d9f2b2.jpg,http://localhost/minio/pet-service/services/33b25d1c-298e-490e-882a-a9a715a907cd.jpg', 1),
(4, 1, '基础训练', 'TRAINING_BASIC', 31, '专业宠物行为训练课程，含基本服从训练、社交训练、定点排便训练、不吠叫训练，持证训练师一对一指导', 200.00, 'session', 60, 'slot', 'http://localhost/minio/pet-service/services/e83dbb6a-cd15-4807-aa93-5714054351e3.jpg,http://localhost/minio/pet-service/services/37fc5a5c-31ec-4267-8f66-a8af8c336e3c.jpg', 1),
(5, 1, '标准遛弯', 'WALK_STANDARD', 41, '专业遛狗服务，每日30-60分钟户外活动，含安全牵引、拾便清理、提供实时路线分享，让工作繁忙的您无后顾之忧', 60.00, 'session', 60, 'slot', 'http://localhost/minio/pet-service/services/34e87304-8be2-4d38-9ff5-dc31b9bbf7ef.jpg,http://localhost/minio/pet-service/services/54bb09f6-e4ef-4aba-bff7-e28fe0288518.jpg', 1),
(6, 1, '常规体检', 'MEDICAL_CHECKUP', 51, '专业宠物医疗护理服务，含定期体检、疫苗注射、驱虫护理、伤口处理、术后护理，由合作宠物医院医生在店内提供服务', 180.00, 'session', 60, 'slot', 'http://localhost/minio/pet-service/services/b4cb1d2d-85e0-4e95-b93d-ff014c9bf01f.jpg,http://localhost/minio/pet-service/services/e37e4399-42c0-4b79-9412-4e82f3f7ed2c.jpg', 1);

-- 联系人不保存住址，订单的交接位置始终来自门店。
INSERT IGNORE INTO address_wsh (id_wsh, user_id_wsh, name_wsh, phone_wsh, address_wsh, is_default_wsh)
SELECT id_wsh, id_wsh, nickname_wsh, phone_wsh, '', 1
FROM user_wsh WHERE id_wsh IN (1, 2);

INSERT IGNORE INTO `pet_wsh` (`id_wsh`, `owner_id_wsh`, `name_wsh`, `type_wsh`, `breed_wsh`, `age_wsh`, `weight_wsh`, `gender_wsh`, `sterilized_wsh`, `vaccinated_wsh`, `description_wsh`) VALUES
(3, 1, 'AdminPet', '狗', '泰迪', 2, 6.0, 1, 1, 1, 'Admin测试用宠物');

-- 两笔历史订单保留原价和实付。其余订单使用同一只宠物，按时间依次完成、在住、已分配、待分配、待付款。
-- 同一批订单以同一时刻为基准，接收窗口为 10 分钟。未支付或未派单时负责人为空。
INSERT IGNORE INTO pet_order_wsh (
    id_wsh, order_no_wsh, owner_id_wsh, pet_id_wsh, keeper_id_wsh, merchant_id_wsh, service_id_wsh,
    start_date_wsh, end_date_wsh, billing_unit_wsh, quantity_wsh, unit_price_wsh, duration_minutes_wsh,
    delivery_time_wsh, receiver_available_start_wsh, receiver_available_end_wsh, pickup_time_wsh,
    delivery_address_wsh, delivery_latitude_wsh, delivery_longitude_wsh, delivery_location_source_wsh,
    pickup_address_wsh, pickup_latitude_wsh, pickup_longitude_wsh, pickup_location_source_wsh,
    emergency_contact_name_wsh, emergency_contact_phone_wsh, handover_code_wsh, pickup_code_wsh,
    total_amount_wsh, discount_wsh, final_amount_wsh, settlement_amount_wsh, status_wsh,
    received_at_wsh, started_at_wsh, checkout_confirmed_at_wsh, completed_at_wsh, created_at_wsh, updated_at_wsh)
WITH demo (id_wsh, order_no_wsh, pet_id_wsh, keeper_id_wsh, start_date_wsh, quantity_wsh, unit_price_wsh,
           discount_wsh, status_wsh, handover_code_wsh, pickup_code_wsh) AS (
    SELECT 1, 'ORDDEMO20260601', 1, 1, DATE '2026-06-01', 3, 150.00, 50.00, 'completed',   '5182', '3067'
    UNION ALL SELECT 2, 'ORDDEMO20260610',      2, 2,    DATE '2026-06-10',         2, 120.00, 0, 'completed',   '7429', '0815'
    UNION ALL SELECT 3, 'ORD_ADMIN_PENDING',    3, NULL, CURDATE() + INTERVAL 12 DAY, 2, 150.00, 0, 'pending',     '2143', '9081'
    UNION ALL SELECT 4, 'ORD_ADMIN_PAID',       3, NULL, CURDATE() + INTERVAL 7 DAY,  4, 150.00, 0, 'paid',        '5521', '6634'
    UNION ALL SELECT 5, 'ORD_ADMIN_CONFIRMED',  3, 1,    CURDATE() + INTERVAL 4 DAY,  2, 150.00, 0, 'confirmed',   '8874', '1207'
    UNION ALL SELECT 6, 'ORD_ADMIN_INPROGRESS', 3, 1,    CURDATE() - INTERVAL 1 DAY,  3, 150.00, 0, 'in_progress', '3390', '0452'
    UNION ALL SELECT 7, 'ORD_ADMIN_COMPLETED',  3, 1,    CURDATE() - INTERVAL 5 DAY,  3, 150.00, 0, 'completed',   '6718', '7730'
), booking AS (
    SELECT d.*, TIMESTAMP(start_date_wsh, '14:00:00') AS arrival_wsh,
           TIMESTAMP(start_date_wsh + INTERVAL quantity_wsh DAY, '14:30:00') AS departure_wsh,
           unit_price_wsh * quantity_wsh AS total_wsh,
           LEAST(IF(status_wsh = 'confirmed', NOW() - INTERVAL 1 MINUTE, NOW()),
                 TIMESTAMP(start_date_wsh - INTERVAL 1 DAY, '12:00:00')) AS created_at_wsh
    FROM demo d
)
SELECT b.id_wsh, b.order_no_wsh, p.owner_id_wsh, p.id_wsh, b.keeper_id_wsh, m.id_wsh, s.id_wsh,
       b.start_date_wsh, DATE(b.departure_wsh), s.unit_wsh, b.quantity_wsh, b.unit_price_wsh, s.duration_minutes_wsh,
       b.arrival_wsh, b.arrival_wsh, b.arrival_wsh + INTERVAL 10 MINUTE, b.departure_wsh,
       m.address_wsh, m.latitude_wsh, m.longitude_wsh, 'merchant',
       m.address_wsh, m.latitude_wsh, m.longitude_wsh, 'merchant',
       a.name_wsh, a.phone_wsh, b.handover_code_wsh, b.pickup_code_wsh,
       b.total_wsh, b.discount_wsh, b.total_wsh - b.discount_wsh, b.total_wsh - b.discount_wsh, b.status_wsh,
       IF(b.status_wsh IN ('completed', 'in_progress'), b.arrival_wsh, NULL),
       IF(b.status_wsh IN ('completed', 'in_progress'), b.arrival_wsh + INTERVAL 5 MINUTE, NULL),
       IF(b.status_wsh = 'completed', b.departure_wsh, NULL), IF(b.status_wsh = 'completed', b.departure_wsh, NULL),
       b.created_at_wsh, CASE b.status_wsh WHEN 'completed' THEN b.departure_wsh
                         WHEN 'in_progress' THEN b.arrival_wsh + INTERVAL 5 MINUTE ELSE b.created_at_wsh END
FROM booking b
JOIN pet_wsh p ON p.id_wsh = b.pet_id_wsh
JOIN address_wsh a ON a.user_id_wsh = p.owner_id_wsh AND a.id_wsh = p.owner_id_wsh
JOIN pet_service_wsh s ON s.id_wsh = 1
JOIN merchant_wsh m ON m.id_wsh = s.merchant_id_wsh;

-- 只为本脚本已付款的订单生成成功支付记录，重复导入不触碰后来由应用支付的订单。
INSERT IGNORE INTO payment_wsh (id_wsh, order_id_wsh, order_no_wsh, pay_no_wsh, amount_wsh, method_wsh,
                               purpose_wsh, status_wsh, paid_at_wsh, created_at_wsh, updated_at_wsh)
SELECT id_wsh, id_wsh, order_no_wsh, CONCAT('PAYDEMO', LPAD(id_wsh, 8, '0')), final_amount_wsh,
       IF(id_wsh = 2, 'balance', 'wechat'), 'order', 'success', created_at_wsh, created_at_wsh, created_at_wsh
FROM pet_order_wsh
WHERE order_no_wsh IN ('ORDDEMO20260601', 'ORDDEMO20260610', 'ORD_ADMIN_PAID',
                       'ORD_ADMIN_CONFIRMED', 'ORD_ADMIN_INPROGRESS', 'ORD_ADMIN_COMPLETED');

-- 按实际支付和结算生成演示账务，系统钱包只保留未结算部分，供退款或接走时结算。
CREATE TEMPORARY TABLE demo_postings_wsh AS
WITH paid AS (
    SELECT p.id_wsh AS payment_id_wsh, p.amount_wsh, p.paid_at_wsh, o.id_wsh AS order_id_wsh,
           o.owner_id_wsh, o.completed_at_wsh, m.user_id_wsh AS merchant_user_id_wsh
    FROM payment_wsh p
    JOIN pet_order_wsh o ON o.id_wsh = p.order_id_wsh
    JOIN merchant_wsh m ON m.id_wsh = o.merchant_id_wsh
    WHERE p.id_wsh IN (1, 2, 4, 5, 6, 7) AND p.pay_no_wsh = CONCAT('PAYDEMO', LPAD(p.id_wsh, 8, '0'))
)
SELECT 0 AS user_id_wsh, amount_wsh, 'payment' AS type_wsh, order_id_wsh, 'payment' AS business_type_wsh,
       payment_id_wsh AS business_id_wsh, CONCAT('payment:', payment_id_wsh, ':system') AS request_id_wsh,
       paid_at_wsh AS created_at_wsh
FROM paid
UNION ALL
SELECT owner_id_wsh, amount_wsh, 'recharge', NULL, 'wallet_recharge', owner_id_wsh,
       'recharge:2:demo', paid_at_wsh - INTERVAL 1 MINUTE FROM paid WHERE payment_id_wsh = 2
UNION ALL
SELECT owner_id_wsh, -amount_wsh, 'payment', order_id_wsh, 'payment', payment_id_wsh,
       CONCAT('payment:', payment_id_wsh, ':owner'), paid_at_wsh FROM paid WHERE payment_id_wsh = 2
UNION ALL
SELECT 0, -amount_wsh, 'settlement', order_id_wsh, 'order', order_id_wsh,
       CONCAT('settlement:order:', order_id_wsh, ':out'), completed_at_wsh FROM paid WHERE order_id_wsh IN (1, 2, 7) AND completed_at_wsh IS NOT NULL
UNION ALL
SELECT merchant_user_id_wsh, amount_wsh, 'settlement', order_id_wsh, 'order', order_id_wsh,
       CONCAT('settlement:order:', order_id_wsh, ':in'), completed_at_wsh FROM paid WHERE order_id_wsh IN (1, 2, 7) AND completed_at_wsh IS NOT NULL;

INSERT IGNORE INTO wallet_wsh (user_id_wsh, balance_wsh, created_at_wsh, updated_at_wsh)
SELECT user_id_wsh, SUM(amount_wsh), MIN(created_at_wsh), MAX(created_at_wsh)
FROM demo_postings_wsh GROUP BY user_id_wsh;

INSERT IGNORE INTO wallet_transaction_wsh (
    wallet_id_wsh, user_id_wsh, type_wsh, amount_wsh, balance_before_wsh, balance_after_wsh,
    frozen_before_wsh, frozen_after_wsh, direction_wsh, business_type_wsh, business_id_wsh,
    request_id_wsh, order_id_wsh, description_wsh, created_at_wsh)
SELECT w.id_wsh, t.user_id_wsh, t.type_wsh, t.amount_wsh, t.after_wsh - t.amount_wsh, t.after_wsh,
       0, 0, IF(t.amount_wsh < 0, 'out', 'in'), t.business_type_wsh, t.business_id_wsh,
       t.request_id_wsh, t.order_id_wsh, '演示订单账务', t.created_at_wsh
FROM (
    SELECT d.*, SUM(amount_wsh) OVER (PARTITION BY user_id_wsh ORDER BY created_at_wsh, request_id_wsh) AS after_wsh
    FROM demo_postings_wsh d
) t
JOIN wallet_wsh w ON w.user_id_wsh = t.user_id_wsh
ORDER BY t.created_at_wsh, t.request_id_wsh;
DROP TEMPORARY TABLE demo_postings_wsh;

INSERT IGNORE INTO `rating_wsh` (`id_wsh`, `order_id_wsh`, `user_id_wsh`, `target_id_wsh`, `target_type_wsh`, `score_wsh`, `content_wsh`) VALUES
(1, 1, 2, 1, 'keeper', 5, '服务非常好！'),
(2, 1, 2, 1, 'merchant', 4, '环境不错。');

-- 开通/续费时赠送专用满减券，普通用户不能直接领取。
INSERT IGNORE INTO `coupon_template_wsh`
    (`id_wsh`, `name_wsh`, `type_wsh`, `threshold_amount_wsh`, `discount_amount_wsh`, `total_quantity_wsh`,
     `per_user_limit_wsh`, `valid_from_wsh`, `valid_to_wsh`, `scope_type_wsh`)
VALUES (1, '会员满减券', 'amount', 100, 10, 0, 2, '2020-01-01', '2099-12-31', 'membership');

INSERT IGNORE INTO `member_plan_wsh`
    (`code_wsh`, `name_wsh`, `level_wsh`, `price_wsh`, `duration_days_wsh`, `coupon_template_id_wsh`, `coupon_count_wsh`)
SELECT p.code, p.name, p.level_no, p.price, p.days_count, t.id_wsh, p.coupons
FROM (SELECT 'MONTH' code, '月度会员' name, 1 level_no, 19.90 price, 30 days_count, 1 coupons
      UNION ALL SELECT 'QUARTER', '季度会员', 2, 49.90, 90, 2) p
JOIN coupon_template_wsh t ON t.id_wsh = 1 AND t.scope_type_wsh = 'membership';
