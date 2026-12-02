package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * 看护者开始服务的请求体；携带开始服务照片。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class OrderStartRequestDTO {
    /**
     * 用途：订单号
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:574）
     * 必填性：HARD：@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：非空
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→400
     */
    @Schema(description = "订单号")
    @NotBlank(message = "订单号不能为空")
    private String order_no_wsh;
    /**
     * 用途：开始服务照片
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:574）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "开始服务照片")
    private String start_photo_wsh;
}
