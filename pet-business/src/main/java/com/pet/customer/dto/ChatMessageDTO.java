package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天消息响应，由服务端从消息实体投影。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ChatMessageDTO {
    @Schema(description = "消息ID")
    private Long id_wsh;
    @Schema(description = "发送者用户ID")
    private Long from_user_id_wsh;
    @Schema(description = "接收者用户ID")
    private Long to_user_id_wsh;
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    @Schema(description = "消息内容")
    private String content_wsh;
    @Schema(description = "消息类型")
    private String type_wsh;
    @Schema(description = "文件URL")
    private String file_url_wsh;
    @Schema(description = "是否已读")
    private Integer read_wsh;
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
