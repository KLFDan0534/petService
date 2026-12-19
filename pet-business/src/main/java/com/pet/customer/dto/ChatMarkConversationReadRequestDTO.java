package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 将会话标记为已读请求，可附加订单 ID 作为会话过滤维度。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class ChatMarkConversationReadRequestDTO {
    /** 合法值：@NotNull；注解：非 null。；非法处理：缺 → 400（E1）（拒绝）。 */
    @Schema(description = "其他用户ID")
    @NotNull(message = "other user cannot be empty")
    private Long other_user_id_wsh;

    /** 合法值：可选，会话过滤维度。；非法处理：空则不按订单过滤。 */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
}
