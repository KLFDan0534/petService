package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 【会话摘要】会话列表中的一项：对端用户、最近消息与未读数。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class CsConversationDTO {
    @Schema(description = "对端用户ID")
    private Long other_user_id_wsh;
    @Schema(description = "对端用户名称")
    private String other_user_name_wsh;
    private String other_user_avatar_wsh;
    @Schema(description = "订单ID，普通私聊为空")
    private Long order_id_wsh;
    @Schema(description = "最近消息内容")
    private String last_message_wsh;
    @Schema(description = "最近消息时间")
    private LocalDateTime last_time_wsh;
    @Schema(description = "未读消息数")
    private long unread_count_wsh;
    @Schema(description = "对端客服所属商家名称")
    private String merchant_name_wsh;
}
