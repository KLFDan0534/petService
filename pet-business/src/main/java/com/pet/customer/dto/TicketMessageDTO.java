package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 工单消息响应。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class TicketMessageDTO {
    @Schema(description = "消息ID")
    private Long id_wsh;
    @Schema(description = "工单ID")
    private Long ticket_id_wsh;
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    @Schema(description = "消息内容")
    private String content_wsh;
    @Schema(description = "图片附件URL")
    private String file_url_wsh;
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}