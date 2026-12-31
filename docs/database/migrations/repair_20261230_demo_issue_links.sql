-- 仅供本地旧演示批次使用，在 V20261230_002 之前停写、完整备份并保存原关联。
-- 四轮留言共用一套 1..3000 的演示编号。旧外键误用了 (留言序号 % 3000) + 1，
-- 且忽略了主表自增起点。以编号、发送人和每轮固定时间差交叉验证，禁止模糊匹配。
DROP PROCEDURE IF EXISTS repair_demo_issue_links_wsh;
DELIMITER //
CREATE PROCEDURE repair_demo_issue_links_wsh()
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    START TRANSACTION;
    IF (SELECT COUNT(*) FROM ticket_wsh) <> 3000 OR (SELECT COUNT(*) FROM complaint_wsh) <> 3000
       OR (SELECT COUNT(*) FROM ticket_message_wsh) <> 12000 OR (SELECT COUNT(*) FROM complaint_message_wsh) <> 12000
       OR (SELECT COUNT(DISTINCT REGEXP_REPLACE(title_wsh, '[0-9]+', '#')) FROM ticket_wsh) <> 1
       OR (SELECT COUNT(DISTINCT REGEXP_REPLACE(title_wsh, '[0-9]+', '#')) FROM complaint_wsh) <> 1
       OR (SELECT COUNT(DISTINCT REGEXP_REPLACE(content_wsh, '[0-9]+', '#')) FROM ticket_message_wsh) <> 1
       OR (SELECT COUNT(DISTINCT REGEXP_REPLACE(content_wsh, '[0-9]+', '#')) FROM complaint_message_wsh) <> 1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Not the expected demo batch';
    END IF;

    CREATE TEMPORARY TABLE demo_issue_links_wsh (
        ticket_message_id_wsh BIGINT PRIMARY KEY, ticket_id_wsh BIGINT NOT NULL,
        complaint_message_id_wsh BIGINT NOT NULL UNIQUE, complaint_id_wsh BIGINT NOT NULL
    );
    INSERT INTO demo_issue_links_wsh
    SELECT tm.id_wsh, t.id_wsh, cm.id_wsh, c.id_wsh
    FROM ticket_message_wsh tm
    JOIN complaint_message_wsh cm ON cm.id_wsh = tm.id_wsh - 1249 + 1917
    JOIN ticket_wsh t ON t.id_wsh = 1085 + MOD(tm.id_wsh - 1250, 3000)
    JOIN complaint_wsh c ON c.id_wsh = 1191 + MOD(tm.id_wsh - 1250, 3000)
    WHERE tm.id_wsh BETWEEN 1250 AND 13249
      AND CAST(REGEXP_SUBSTR(tm.content_wsh, '[0-9]+') AS UNSIGNED) = tm.id_wsh - 1249
      AND CAST(REGEXP_SUBSTR(cm.content_wsh, '[0-9]+') AS UNSIGNED) = cm.id_wsh - 1917
      AND CAST(REGEXP_SUBSTR(t.title_wsh, '[0-9]+') AS UNSIGNED) = t.id_wsh - 1084
      AND CAST(REGEXP_SUBSTR(t.content_wsh, '[0-9]+') AS UNSIGNED) = t.id_wsh - 1084
      AND CAST(REGEXP_SUBSTR(c.title_wsh, '[0-9]+') AS UNSIGNED) = c.id_wsh - 1190
      AND CAST(REGEXP_SUBSTR(c.content_wsh, '[0-9]+') AS UNSIGNED) = c.id_wsh - 1190
      AND t.user_id_wsh = tm.user_id_wsh AND c.owner_id_wsh = cm.from_user_id_wsh
      AND t.user_id_wsh = c.owner_id_wsh AND t.order_id_wsh = c.order_id_wsh
      AND t.merchant_id_wsh = c.merchant_id_wsh AND t.created_at_wsh = c.created_at_wsh
      AND tm.created_at_wsh = cm.created_at_wsh
      AND TIMESTAMPDIFF(SECOND, tm.created_at_wsh, t.created_at_wsh) = ((tm.id_wsh - 1250) DIV 3000) * 180000
      AND tm.ticket_id_wsh = MOD(tm.id_wsh - 1249, 3000) + 1
      AND cm.complaint_id_wsh = tm.ticket_id_wsh;
    IF (SELECT COUNT(*) FROM demo_issue_links_wsh) <> 12000 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Incomplete demo link evidence. No changes applied';
    END IF;

    UPDATE ticket_message_wsh m JOIN demo_issue_links_wsh l ON l.ticket_message_id_wsh = m.id_wsh
    SET m.ticket_id_wsh = l.ticket_id_wsh;
    UPDATE complaint_message_wsh m JOIN demo_issue_links_wsh l ON l.complaint_message_id_wsh = m.id_wsh
    SET m.complaint_id_wsh = l.complaint_id_wsh;
    DROP TEMPORARY TABLE demo_issue_links_wsh;
    COMMIT;
END//
DELIMITER ;
CALL repair_demo_issue_links_wsh();
DROP PROCEDURE repair_demo_issue_links_wsh;
