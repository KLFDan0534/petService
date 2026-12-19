package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 工单详情响应，含处理人、发起用户与商家名称。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>status_wsh 合法值来自 TicketServiceImpl 私有常量：pending/processing/resolved/closed；category/priority 为 DTO/schema 字面量。
 */
@Data
public class TicketDTO {
    @Schema(description = "工单ID")
    private Long id_wsh;
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;
    @Schema(description = "关联订单ID")
    private Long order_id_wsh;
    @Schema(description = "工单标题")
    private String title_wsh;
    @Schema(description = "工单内容")
    private String content_wsh;
    @Schema(description = "工单分类")
    private String category_wsh;
    @Schema(description = "工单优先级")
    private String priority_wsh;
    @Schema(description = "工单状态")
    private String status_wsh;
    @Schema(description = "处理结果")
    private String result_wsh;
    @Schema(description = "处理人ID")
    private Long assignee_id_wsh;
    @Schema(description = "发起用户名称")
    private String user_name_wsh;
    @Schema(description = "所属商家名称")
    private String merchant_name_wsh;
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
