package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * 【确认接走（完成订单）请求】
 *
 * 业务作用：
 * keeper 在宠物实际被接走时输入独立接走码，服务端据此固定计费交接时刻并结算晚接费。
 * 与送达用的 handover_code_wsh 是两套独立凭证，不能用送达码完成订单。
 *
 * 约定：
 * - 接走码固定 4 位数字；校验保留字符串形态以保留前导 0。
 * - 不接受前端提供实际接走时刻或金额，全部由服务端计算。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class OrderCompleteRequestDTO {
    /**
     * 用途：订单号
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:653）
     * 必填性：HARD：@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：非空
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→400
     */
    @Schema(description = "订单号")
    @NotBlank(message = "订单号不能为空")
    private String order_no_wsh;
    /**
     * 用途：独立接走码（4 位数字）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:653）
     * 必填性：HARD：@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：4位数字且等于本单接走码
     * 约束：注解强制 + Service 后续校验
     * 非法处理：格式/不匹配→400
     */
    @Schema(description = "独立接走码（4 位数字）")
    @NotBlank(message = "接走码不能为空")
    private String pickup_code_wsh;
}
