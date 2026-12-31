-- MySQL 8。备份、停写及停止消费后执行，按原公开编号还原，保留合并后新增的记录。
DROP PROCEDURE IF EXISTS split_complaints_wsh;
DELIMITER //
CREATE PROCEDURE split_complaints_wsh()
phase: BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
                   AND table_name = 'ticket_wsh' AND column_name = 'kind_wsh') THEN
        LEAVE phase;
    END IF;
    CREATE TABLE split_ticket_wsh LIKE ticket_wsh;
    CREATE TABLE split_message_wsh LIKE ticket_message_wsh;
    INSERT INTO split_ticket_wsh SELECT * FROM ticket_wsh WHERE kind_wsh = 'ticket';
    INSERT INTO split_message_wsh SELECT m.* FROM ticket_message_wsh m
        JOIN split_ticket_wsh t ON t.id_wsh = m.ticket_id_wsh;
    ALTER TABLE split_ticket_wsh
        DROP kind_wsh, DROP legacy_complaint_id_wsh, DROP target_id_wsh, DROP target_type_wsh, DROP images_wsh,
        MODIFY title_wsh VARCHAR(200) NOT NULL, MODIFY result_wsh VARCHAR(2000), COMMENT = '客服工单';
    ALTER TABLE split_message_wsh
        DROP legacy_complaint_message_id_wsh, DROP to_user_id_wsh,
        MODIFY user_id_wsh BIGINT NOT NULL, MODIFY content_wsh TEXT NOT NULL;

    CREATE TABLE `split_complaint_wsh` (
        `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
        `order_id_wsh` BIGINT,
        `merchant_id_wsh` BIGINT,
        `owner_id_wsh` BIGINT NOT NULL,
        `target_id_wsh` BIGINT,
        `target_type_wsh` VARCHAR(20) COMMENT 'merchant/keeper',
        `title_wsh` VARCHAR(200),
        `content_wsh` TEXT,
        `images_wsh` TEXT,
        `status_wsh` VARCHAR(20) DEFAULT 'pending' COMMENT 'pending/processing/resolved/rejected',
        `result_wsh` TEXT,
        `deleted_wsh` TINYINT DEFAULT 0,
        `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
        `updated_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        INDEX `idx_complaint_owner_created` (`owner_id_wsh`, `created_at_wsh`),
        INDEX `idx_complaint_merchant_created` (`merchant_id_wsh`, `created_at_wsh`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

    CREATE TABLE `split_complaint_message_wsh` (
        `id_wsh` BIGINT AUTO_INCREMENT PRIMARY KEY,
        `complaint_id_wsh` BIGINT NOT NULL COMMENT '投诉ID',
        `from_user_id_wsh` BIGINT COMMENT '发送人ID',
        `to_user_id_wsh` BIGINT COMMENT '接收人ID',
        `content_wsh` TEXT COMMENT '消息内容',
        `file_url_wsh` VARCHAR(500) COMMENT '图片附件URL',
        `is_read_wsh` TINYINT DEFAULT 0 COMMENT '是否已读',
        `deleted_wsh` TINYINT DEFAULT 0,
        `created_at_wsh` DATETIME DEFAULT CURRENT_TIMESTAMP,
        INDEX `idx_cm_complaint` (`complaint_id_wsh`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投诉沟通消息';

    INSERT INTO split_complaint_wsh
    SELECT COALESCE(legacy_complaint_id_wsh, id_wsh), order_id_wsh, merchant_id_wsh, user_id_wsh,
           target_id_wsh, target_type_wsh, title_wsh, content_wsh, images_wsh, status_wsh,
           result_wsh, deleted_wsh, created_at_wsh, updated_at_wsh
    FROM ticket_wsh WHERE kind_wsh = 'complaint';
    INSERT INTO split_complaint_message_wsh
    SELECT COALESCE(m.legacy_complaint_message_id_wsh, m.id_wsh), COALESCE(t.legacy_complaint_id_wsh, t.id_wsh),
           m.user_id_wsh, m.to_user_id_wsh, m.content_wsh, m.file_url_wsh, m.is_read_wsh, m.deleted_wsh, m.created_at_wsh
    FROM ticket_message_wsh m JOIN ticket_wsh t ON m.ticket_id_wsh = t.id_wsh WHERE t.kind_wsh = 'complaint';

    IF (SELECT COUNT(*) FROM ticket_wsh) <> (SELECT COUNT(*) FROM split_ticket_wsh) + (SELECT COUNT(*) FROM split_complaint_wsh)
       OR (SELECT COUNT(*) FROM ticket_message_wsh) <> (SELECT COUNT(*) FROM split_message_wsh) + (SELECT COUNT(*) FROM split_complaint_message_wsh) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Issue counts differ: check writers, kinds and orphan messages';
    END IF;
    RENAME TABLE ticket_wsh TO merged_ticket_wsh, ticket_message_wsh TO merged_message_wsh,
                 split_ticket_wsh TO ticket_wsh, split_message_wsh TO ticket_message_wsh,
                 split_complaint_wsh TO complaint_wsh, split_complaint_message_wsh TO complaint_message_wsh;
    DROP TABLE merged_ticket_wsh, merged_message_wsh;
END//
DELIMITER ;
CALL split_complaints_wsh();
DROP PROCEDURE split_complaints_wsh;
