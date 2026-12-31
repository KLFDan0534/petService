package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 通知响应；related_id_wsh 的含义由 type_wsh 决定（多态关联）。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class NotificationDTO {
    @Schema(description = "通知ID")
    private Long id_wsh;
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    @Schema(description = "通知触发者用户ID（无明确触发者时为空）")
    private Long sender_id_wsh;
    @Schema(description = "目标用户昵称或用户名")
    private String user_name_wsh;
    @Schema(description = "通知标题")
    private String title_wsh;
    @Schema(description = "通知内容")
    private String content_wsh;
    @Schema(description = "通知类型")
    private String type_wsh;
    @Schema(description = "是否已读（0-未读 1-已读）")
    private Integer is_read_wsh;
    @Schema(description = "关联业务ID（多态关联，含义由 type_wsh 决定：order/order_fulfillment/order_feedback/order_paid/care_record/settlement/service_comment=订单ID，refund=退款单ID，refund_result=退款单ID或订单ID，refund_admin=退款单ID，notice=公告ID，complaint=投诉ID，ticket=工单ID，chat=用户ID，ai_report=宠物ID，report/report_admin=审核记录ID；无关联业务时为空）")
    private Long related_id_wsh;
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    @Schema(description = "同来源聚合条数（仅用户通知列表接口填充，其余接口为空）")
    private Integer group_count_wsh;
    @Schema(description = "同来源未读条数（仅用户通知列表接口填充，其余接口为空）")
    private Integer group_unread_wsh;
    @Schema(description = "同来源全部通知ID，用于整组标记已读（仅用户通知列表接口填充）")
    private java.util.List<Long> group_ids_wsh;
}