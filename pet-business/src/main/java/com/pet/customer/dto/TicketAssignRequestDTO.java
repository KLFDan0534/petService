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

    /** 合法值：处理人须存在。；非法处理：null/不存在 → 404（:284-285）。 */
    @Schema(description = "处理人ID")
    private Long assignee_id_wsh;
}
