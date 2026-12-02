package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 为订单指派目标看护者的请求体；看护者须属于订单所属商家。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class OrderAssignRequestDTO {
    /**
     * 用途：订单号
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:500）
     * 必填性：HARD：@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：非空
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→400
     */
    @Schema(description = "订单号")
    @NotBlank(message = "orderNo cannot be empty")
    private String order_no_wsh;
    /**
     * 用途：目标看护者ID（必须是订单所属商家名下的看护者）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:500）
     * 必填性：HARD：@NotNull 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：须属订单商家
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→400；非本店→403
     */
    @Schema(description = "目标看护者ID（必须是订单所属商家名下的看护者）")
    @NotNull(message = "keeperId cannot be empty")
    private Long keeper_id_wsh;
}
