-- 仅用于还原 V20261228_003 执行前的特定批次，先备份并确认后续没有客服变更。
-- 从迁移前备份核对两名补授角色的用户、禁用用户及其关系主键。
-- 在同一 MySQL 8 会话设置下列四个变量后执行，禁止使用 --force。
START TRANSACTION;
CREATE TEMPORARY TABLE rollback_cs_20261228_wsh (
    first_user_wsh BIGINT NOT NULL CHECK (first_user_wsh > 0),
    second_user_wsh BIGINT NOT NULL CHECK (second_user_wsh > 0),
    disabled_user_wsh BIGINT NOT NULL CHECK (disabled_user_wsh > 0),
    relation_wsh BIGINT NOT NULL CHECK (relation_wsh > 0),
    CHECK (first_user_wsh <> second_user_wsh AND disabled_user_wsh NOT IN (first_user_wsh, second_user_wsh))
);
INSERT INTO rollback_cs_20261228_wsh
SELECT @first_user_wsh, @second_user_wsh, @disabled_user_wsh,
       (SELECT id_wsh FROM merchant_customer_service_wsh
        WHERE id_wsh = @relation_wsh AND user_id_wsh = @disabled_user_wsh
          AND deleted_wsh = 0 AND status_wsh = 'terminated' FOR UPDATE);

-- 撤销本批次补授的客服角色。
DELETE ur FROM user_role_wsh ur
JOIN role_wsh r ON r.id_wsh = ur.role_id_wsh
JOIN rollback_cs_20261228_wsh b ON ur.user_id_wsh IN (b.first_user_wsh, b.second_user_wsh)
WHERE r.code_wsh = 'CUSTOMER_SERVICE';

-- 恢复原关系和角色。
UPDATE merchant_customer_service_wsh m
JOIN rollback_cs_20261228_wsh b ON m.id_wsh = b.relation_wsh AND m.user_id_wsh = b.disabled_user_wsh
SET m.status_wsh = 'approved'
WHERE m.deleted_wsh = 0;

UPDATE user_role_wsh ur
JOIN role_wsh r ON r.id_wsh = ur.role_id_wsh
JOIN rollback_cs_20261228_wsh b ON ur.user_id_wsh = b.disabled_user_wsh
SET ur.deleted_wsh = 0
WHERE r.code_wsh = 'CUSTOMER_SERVICE';
DROP TEMPORARY TABLE rollback_cs_20261228_wsh;
COMMIT;
