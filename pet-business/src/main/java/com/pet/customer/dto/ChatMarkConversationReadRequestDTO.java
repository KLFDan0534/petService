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
    /**
     * 用途：其他用户ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull；注解：非 null。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:208-224
     * 非法处理：缺 → 400（E1）（拒绝）。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:208-224。
     */
    @Schema(description = "其他用户ID")
    @NotNull(message = "other user cannot be empty")
    private Long other_user_id_wsh;

    /**
     * 用途：订单ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：可选，会话过滤维度。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:208-224
     * 非法处理：空则不按订单过滤。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:208-224。
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
}
