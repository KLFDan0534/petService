package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 取消订单的请求体；可用订单 ID 或订单号定位，服务端校验归属与前置状态。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点未加 {@code @Valid}，注解不生效，参数合法性实际由 Service 层校验。
 */
@Getter
@Setter
public class OrderCancelRequestDTO {
    /**
     * 用途：订单ID
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，OrderController.java:434）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：存在且属本人
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：有值时优先走按 ID 取消；订单不存在/非本人/非待付款均抛 BusinessException(String)（默认 code=500），会被误报为 HTTP 500
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：订单号
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，OrderController.java:434）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：非空订单号
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：无订单 ID 时按订单号取消；订单号为空/查无订单最终抛 BusinessException(String)（默认 code=500），会被误报为 HTTP 500
     */
    @Schema(description = "订单号")
    private String order_no_wsh;
}
