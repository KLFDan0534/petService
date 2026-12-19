package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 解决工单请求，已解决且结论不同则拒绝。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class TicketResolveRequestDTO {

    /** 合法值：终态不可覆盖。；非法处理：已解决且结论不同 → 400（:343-346）（拒绝）。 */
    @Schema(description = "处理结果")
        private String result_wsh;
}
