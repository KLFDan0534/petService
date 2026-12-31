-- MySQL 8。先备份并停止写入和消息消费。仅在校验成功后原子切换，失败时保留原表。
DROP PROCEDURE IF EXISTS merge_complaints_wsh;
DELIMITER //
CREATE PROCEDURE merge_complaints_wsh()
phase: BEGIN
    DECLARE ticket_base, message_base BIGINT;
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
               AND table_name = 'ticket_wsh' AND column_name = 'kind_wsh') THEN
        LEAVE phase;
    END IF;
    IF EXISTS (SELECT 1 FROM ticket_message_wsh m LEFT JOIN ticket_wsh t ON t.id_wsh = m.ticket_id_wsh WHERE t.id_wsh IS NULL)
       OR EXISTS (SELECT 1 FROM complaint_message_wsh m LEFT JOIN complaint_wsh c ON c.id_wsh = m.complaint_id_wsh WHERE c.id_wsh IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Orphan issue messages: reconcile before migration';
    END IF;

    CREATE TABLE merged_ticket_wsh LIKE ticket_wsh;
    CREATE TABLE merged_message_wsh LIKE ticket_message_wsh;
    INSERT INTO merged_ticket_wsh SELECT * FROM ticket_wsh;
    INSERT INTO merged_message_wsh SELECT * FROM ticket_message_wsh;
    ALTER TABLE merged_ticket_wsh
        ADD kind_wsh VARCHAR(16) NOT NULL DEFAULT 'ticket',
        ADD legacy_complaint_id_wsh BIGINT UNIQUE,
        ADD target_id_wsh BIGINT, ADD target_type_wsh VARCHAR(20), ADD images_wsh TEXT,
        MODIFY title_wsh VARCHAR(200), MODIFY result_wsh TEXT,
        COMMENT = '工单与投诉';
    ALTER TABLE merged_message_wsh
        ADD legacy_complaint_message_id_wsh BIGINT UNIQUE,
        ADD to_user_id_wsh BIGINT, MODIFY user_id_wsh BIGINT, MODIFY content_wsh TEXT;

    -- 各自向后平移，保证新自增编号大于两边所有历史公开编号。普通工单原分类不变。
    SELECT COALESCE(MAX(id_wsh), 0) INTO ticket_base FROM ticket_wsh;
    SELECT COALESCE(MAX(id_wsh), 0) INTO message_base FROM ticket_message_wsh;
    INSERT INTO merged_ticket_wsh
        (id_wsh, kind_wsh, legacy_complaint_id_wsh, user_id_wsh, merchant_id_wsh, order_id_wsh,
         target_id_wsh, target_type_wsh, title_wsh, content_wsh, images_wsh, status_wsh,
         result_wsh, deleted_wsh, created_at_wsh, updated_at_wsh)
    SELECT ticket_base + id_wsh, 'complaint', id_wsh, owner_id_wsh, merchant_id_wsh, order_id_wsh,
           target_id_wsh, target_type_wsh, title_wsh, content_wsh, images_wsh, status_wsh,
           result_wsh, deleted_wsh, created_at_wsh, updated_at_wsh
    FROM complaint_wsh;
    INSERT INTO merged_message_wsh
        (id_wsh, legacy_complaint_message_id_wsh, ticket_id_wsh, user_id_wsh, to_user_id_wsh,
         content_wsh, file_url_wsh, is_read_wsh, deleted_wsh, created_at_wsh)
    SELECT message_base + id_wsh, id_wsh, ticket_base + complaint_id_wsh, from_user_id_wsh, to_user_id_wsh,
           content_wsh, file_url_wsh, is_read_wsh, deleted_wsh, created_at_wsh
    FROM complaint_message_wsh;

    IF (SELECT COUNT(*) FROM merged_ticket_wsh) <> (SELECT COUNT(*) FROM ticket_wsh) + (SELECT COUNT(*) FROM complaint_wsh)
       OR (SELECT COUNT(*) FROM merged_message_wsh) <> (SELECT COUNT(*) FROM ticket_message_wsh) + (SELECT COUNT(*) FROM complaint_message_wsh) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Issue counts changed: stop all writers before migration';
    END IF;
    RENAME TABLE ticket_wsh TO old_ticket_wsh, ticket_message_wsh TO old_message_wsh,
                 complaint_wsh TO old_complaint_wsh, complaint_message_wsh TO old_complaint_message_wsh,
                 merged_ticket_wsh TO ticket_wsh, merged_message_wsh TO ticket_message_wsh;
    DROP TABLE old_ticket_wsh, old_message_wsh, old_complaint_wsh, old_complaint_message_wsh;
END//
DELIMITER ;
CALL merge_complaints_wsh();
DROP PROCEDURE merge_complaints_wsh;
