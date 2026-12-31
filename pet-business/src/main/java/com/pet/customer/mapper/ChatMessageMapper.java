package com.pet.customer.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.customer.dto.CsConversationDTO;
import com.pet.customer.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 聊天消息数据访问接口，提供 ChatMessage 实体的基础 CRUD 操作。
 * 映射表 chat_message_wsh。
 */
@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    // 同一联系人可能有多笔订单，普通私聊的 order_id 为 NULL，未读数也按这个范围计算。
    @Select("""
            SELECT c.other_user_id_wsh, c.order_id_wsh, c.unread_count_wsh,
                   COALESCE(NULLIF(u.nickname_wsh, ''), u.username_wsh) AS other_user_name_wsh,
                   u.avatar_wsh AS other_user_avatar_wsh, m.created_at_wsh AS last_time_wsh,
                   COALESCE(NULLIF(m.content_wsh, ''), '[图片]') AS last_message_wsh,
                   CASE WHEN c.order_id_wsh IS NULL THEN cs.merchant_name_wsh ELSE shop.name_wsh END AS merchant_name_wsh
            FROM (
                SELECT CASE WHEN from_user_id_wsh = #{userId} THEN to_user_id_wsh ELSE from_user_id_wsh END AS other_user_id_wsh,
                       order_id_wsh, MAX(id_wsh) AS last_id,
                       SUM(CASE WHEN to_user_id_wsh = #{userId} AND read_wsh = 0 THEN 1 ELSE 0 END) AS unread_count_wsh
                FROM chat_message_wsh
                WHERE deleted_wsh = 0 AND (from_user_id_wsh = #{userId} OR to_user_id_wsh = #{userId})
                GROUP BY other_user_id_wsh, order_id_wsh
            ) c
            JOIN chat_message_wsh m ON m.id_wsh = c.last_id
            LEFT JOIN user_wsh u ON u.id_wsh = c.other_user_id_wsh AND u.deleted_wsh = 0
            LEFT JOIN (
                SELECT mcs.user_id_wsh,
                       GROUP_CONCAT(DISTINCT mw.name_wsh SEPARATOR '、') AS merchant_name_wsh
            """ + MerchantCustomerServiceMapper.ACTIVE_STAFF + """
                GROUP BY mcs.user_id_wsh
            ) cs ON cs.user_id_wsh = c.other_user_id_wsh
            LEFT JOIN pet_order_wsh o ON o.id_wsh = c.order_id_wsh AND o.deleted_wsh = 0
            LEFT JOIN merchant_wsh shop ON shop.id_wsh = o.merchant_id_wsh AND shop.deleted_wsh = 0
            LEFT JOIN keeper_wsh k ON k.id_wsh = o.keeper_id_wsh AND k.deleted_wsh = 0
            WHERE c.order_id_wsh IS NULL
               OR (o.id_wsh IS NOT NULL
                   AND (#{admin} OR #{userId} IN (o.owner_id_wsh, shop.user_id_wsh, k.user_id_wsh))
                   AND c.other_user_id_wsh IN (o.owner_id_wsh, shop.user_id_wsh, k.user_id_wsh))
               OR EXISTS (
                   SELECT 1
            """ + MerchantCustomerServiceMapper.ACTIVE_STAFF + """
                     AND mcs.merchant_id_wsh = o.merchant_id_wsh
                     AND ((o.owner_id_wsh = #{userId} AND mcs.user_id_wsh = c.other_user_id_wsh)
                       OR (o.owner_id_wsh = c.other_user_id_wsh AND mcs.user_id_wsh = #{userId}))
               )
            ORDER BY c.last_id DESC
            """)
    List<CsConversationDTO> selectConversations(@Param("userId") Long userId, @Param("admin") boolean admin);
}
