package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 指派工单处理人请求。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class TicketAssignRequestDTO {

    /**
     * 用途：处理人ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：处理人须存在。
     * 约束：归属/范围：见合法值。校验来源：pb:customer/service/impl/TicketServiceImpl.java:270-302
     * 非法处理：null/不存在 → 404（:284-285）。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:270-302。
     */
    @Schema(description = "处理人ID")
    private Long assignee_id_wsh;
}
