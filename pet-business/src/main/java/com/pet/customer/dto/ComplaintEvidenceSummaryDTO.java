package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 投诉证据聚合统计响应，由服务端按订单汇总消息与服务记录。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ComplaintEvidenceSummaryDTO {
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    @Schema(description = "订单号")
    private String order_no_wsh;
    @Schema(description = "订单状态")
    private String order_status_wsh;
    @Schema(description = "聊天消息数量")
    private Long chat_message_count_wsh;
    @Schema(description = "服务记录数量")
    private Long care_record_count_wsh;
    @Schema(description = "最新聊天时间")
    private LocalDateTime latest_chat_time_wsh;
    @Schema(description = "最新服务记录时间")
    private LocalDateTime latest_care_record_time_wsh;
}
