package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理员手动修正订单状态的请求体；仅允许沿履约链 confirmed→received→in_progress 向前一步。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class OrderUpdateStatusRequestDTO {
    /**
     * 用途：订单状态
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:675）
     * 必填性：HARD：@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：pending/paid/confirmed/received/in_progress/completed/cancelled/refunding/refunded（来源：OrderStatus）；手动接口仅允许 confirmed→received→in_progress（OrderStatus.MANUAL_TRANSITIONS）
     * 约束：注解强制 + Service 后续校验
     * 非法处理：空值→@Valid 400；非法值→BusinessException(String)（默认 code=500），会被误报为 HTTP 500；合法但非当前态允许的转移→400
     */
    @Schema(description = "订单状态")
    @NotBlank(message = "状态不能为空")
    private String status_wsh;
}
