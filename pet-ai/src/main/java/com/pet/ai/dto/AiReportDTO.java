package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * AI 报告响应体：由实体经 Controller 白名单（AiReportController.java:192-199）构造，仅用于出参。
 * <p>
 * 全部字段为服务端生成/派生（AUTO），非请求绑定；必填性、合法值、约束均不适用，
 * 客户端即使传入同名 JSON 字段也会被 IGNORED，不影响响应内容。
 */
@Data
public class AiReportDTO {
    /** 报告ID。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "ID")
    private Long id_wsh;
    /** 订单ID。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /** 宠物ID。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "宠物ID")
    private Long pet_id_wsh;
    /** 寄养人ID。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "寄养人ID")
    private Long keeper_id_wsh;
    /** 报告内容。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "内容")
    private String content_wsh;
    /** 报告类型。来源：服务端实体（AUTO，无白名单）；合法值待确认；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "类型")
    private String type_wsh;
    /** 创建时间。来源：服务端实体（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
