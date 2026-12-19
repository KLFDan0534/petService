package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户发起退款申请的请求体；订单须属于本人，退款原因为商家审核的唯一依据。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class RefundCreateRequestDTO {
    /** 合法值：非空且属本人；约束：注解强制 + Service 后续校验；非法处理：缺→400；非本人→403 */
    @Schema(description = "订单ID")
    @NotNull(message = "订单ID不能为空")
    private Long order_id_wsh;

    /** 合法值：非空≤500；Service 再 trim 校验；约束：注解强制 + Service 后续校验；非法处理：空→400 */
    @Schema(description = "退款原因")
    @NotBlank(message = "请填写退款原因")
    @Size(max = 500, message = "退款原因不能超过 500 个字符")
    private String reason_wsh;
}
