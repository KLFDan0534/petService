package com.pet.customer.mapper;

import com.pet.customer.dto.ServiceCommentDTO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 服务评论查询与写入，直接读写 rating_wsh（只评服务：target_type_wsh 固定 service）。
 */
@Mapper
public interface RatingMapper {

    /**
     * 写入一条服务评价。唯一键 uk_rating_order_user_type(order_id_wsh, user_id_wsh, target_type_wsh)
     * 保证一单只能评一次，重复提交抛 DuplicateKeyException。
     */
    @Insert("""
            INSERT INTO rating_wsh (order_id_wsh, user_id_wsh, target_id_wsh, target_type_wsh, score_wsh, content_wsh)
            VALUES (#{orderId}, #{userId}, #{serviceId}, 'service', #{score}, #{content})
            """)
    int insertServiceRating(@Param("orderId") Long orderId, @Param("userId") Long userId,
                            @Param("serviceId") Long serviceId, @Param("score") Integer score,
                            @Param("content") String content);

    /**
     * 某用户对某订单的服务评价条数：走唯一键 uk_rating_order_user_type(order_id_wsh, user_id_wsh, target_type_wsh)。
     */
    @Select("""
            SELECT COUNT(*) FROM rating_wsh
            WHERE order_id_wsh = #{orderId} AND user_id_wsh = #{userId}
              AND target_type_wsh = 'service' AND target_id_wsh = #{serviceId}
              AND (deleted_wsh IS NULL OR deleted_wsh = 0)
            """)
    int countOrderRating(@Param("orderId") Long orderId, @Param("userId") Long userId,
                         @Param("serviceId") Long serviceId);

    @Select("""
            SELECT r.id_wsh,
                   COALESCE(NULLIF(u.nickname_wsh, ''), NULLIF(u.username_wsh, ''), '匿名用户') AS user_nickname_wsh,
                   u.avatar_wsh AS user_avatar_wsh,
                   r.score_wsh,
                   r.content_wsh,
                   r.images_wsh,
                   r.reply_wsh,
                   r.reply_at_wsh,
                   r.created_at_wsh
            FROM rating_wsh r
            LEFT JOIN user_wsh u ON u.id_wsh = r.user_id_wsh
            WHERE r.target_type_wsh = 'service'
              AND r.target_id_wsh = #{serviceId}
              AND (r.deleted_wsh IS NULL OR r.deleted_wsh = 0)
            ORDER BY r.created_at_wsh DESC
            """)
    List<ServiceCommentDTO> selectServiceComments(@Param("serviceId") Long serviceId);

    /**
     * 某用户提交过的全部服务评价（带服务名），按时间倒序。
     */
    @Select("""
            SELECT r.id_wsh,
                   r.order_id_wsh,
                   r.target_id_wsh AS service_id_wsh,
                   s.name_wsh AS service_name_wsh,
                   r.score_wsh,
                   r.content_wsh,
                   r.images_wsh,
                   r.reply_wsh,
                   r.reply_at_wsh,
                   r.created_at_wsh
            FROM rating_wsh r
            LEFT JOIN pet_service_wsh s ON s.id_wsh = r.target_id_wsh
            WHERE r.target_type_wsh = 'service'
              AND r.user_id_wsh = #{userId}
              AND (r.deleted_wsh IS NULL OR r.deleted_wsh = 0)
            ORDER BY r.created_at_wsh DESC
            """)
    List<ServiceCommentDTO> selectMyServiceComments(@Param("userId") Long userId);
}
