-- 通知增加触发者字段：同一会话里不同发送人的消息分开聚合
-- 无明确触发者（公告、退款、投诉等系统事件）时为 NULL
ALTER TABLE `notification_wsh`
    ADD COLUMN `sender_id_wsh` BIGINT NULL
        COMMENT '通知触发者用户ID（发消息的照护师/商家、转人工的用户等；无明确触发者时为 NULL）'
        AFTER `user_id_wsh`;

-- ============ 旧数据补全 ============

-- 1) 订单聊天消息通知：按同订单 + 同接收人 + 创建时间相差 ≤2 秒匹配聊天记录，取消息发送人
UPDATE `notification_wsh` n
JOIN `chat_message_wsh` c
  ON c.order_id_wsh = n.related_id_wsh
 AND c.to_user_id_wsh = n.user_id_wsh
 AND c.created_at_wsh BETWEEN DATE_SUB(n.created_at_wsh, INTERVAL 2 SECOND)
                          AND DATE_ADD(n.created_at_wsh, INTERVAL 2 SECOND)
SET n.sender_id_wsh = c.from_user_id_wsh
WHERE n.type_wsh = 'order_fulfillment'
  AND n.title_wsh = 'New order message'
  AND n.sender_id_wsh IS NULL;

-- 2) 订单履行类通知（照护动态更新等）：发送人 = 该订单负责看护者绑定的用户账号
UPDATE `notification_wsh` n
JOIN `pet_order_wsh` o ON o.id_wsh = n.related_id_wsh
JOIN `keeper_wsh` k ON k.id_wsh = o.keeper_id_wsh
SET n.sender_id_wsh = k.user_id_wsh
WHERE n.type_wsh = 'order_fulfillment'
  AND n.title_wsh <> 'New order message'
  AND n.sender_id_wsh IS NULL;

-- 3) 客服转人工通知：related_id_wsh 存的是发起会话的用户ID，即发送人
UPDATE `notification_wsh`
SET sender_id_wsh = related_id_wsh
WHERE type_wsh = 'chat'
  AND sender_id_wsh IS NULL
  AND related_id_wsh IS NOT NULL;
