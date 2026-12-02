package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 驳回退款请求体。
 * <p>
 * 驳回原因不是可选项：用户只能从站内信看到这次驳回，没有理由等于没有解释，
 * 客服也无从追溯。因此这里强制必填，并限制长度与 refund_wsh.reject_reason_wsh 对齐。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class RefundRejectRequestDTO {
    /**
     * 用途：驳回原因（必填，会随站内信告知用户）
     * 输入来源：客户端 JSON（@Valid @RequestBody，RefundController.java:197）
     * 必填性：HARD：@Size/@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：非空≤500
     * 约束：注解强制 + Service 后续校验
     * 非法处理：空→400
     */
    @Schema(description = "驳回原因（必填，会随站内信告知用户）")
    @NotBlank(message = "请填写驳回原因")
    @Size(max = 500, message = "驳回原因不能超过 500 个字符")
    private String reject_reason_wsh;
}
