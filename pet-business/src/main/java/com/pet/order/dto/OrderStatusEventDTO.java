package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * SSE 订单状态事件数据；订单状态变更时由服务端广播推送给订阅方。
 */
@Data
public class OrderStatusEventDTO {
    /**
     * 用途：订单ID
     * 输入来源：SSE 订单状态事件广播
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：订单号
     * 输入来源：SSE 订单状态事件广播
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单号")
    private String order_no_wsh;
    /**
     * 用途：订单状态
     * 输入来源：SSE 订单状态事件广播
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：pending/paid/confirmed/received/in_progress/completed/cancelled/refunding/refunded（来源：OrderStatus）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单状态")
    private String status_wsh;
    /**
     * 用途：更新时间
     * 输入来源：SSE 订单状态事件广播
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
