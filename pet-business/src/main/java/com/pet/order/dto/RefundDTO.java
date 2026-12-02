package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款数据传输对象
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Data
public class RefundDTO {
    /**
     * 用途：退款ID
     * 输入来源：退款实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "退款ID")
    private Long id_wsh;
    /**
     * 用途：订单ID
     * 输入来源：退款实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：订单号
     * 输入来源：退款实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单号")
    private String order_no_wsh;
    /**
     * 用途：退款金额
     * 输入来源：退款实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "退款金额")
    private BigDecimal amount_wsh;
    /**
     * 用途：退款原因
     * 输入来源：退款实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "退款原因")
    private String reason_wsh;
    /**
     * 用途：驳回原因（仅驳回时存在）
     * 输入来源：退款实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "驳回原因（仅驳回时存在）")
    private String reject_reason_wsh;
    /**
     * 用途：退款状态
     * 输入来源：退款实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：pending/approved/rejected/completed（来源：RefundStatus）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "退款状态")
    private String status_wsh;
    /**
     * 用途：退款前订单状态
     * 输入来源：退款实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "退款前订单状态")
    private String order_status_before_refund_wsh;
    /**
     * 用途：创建时间
     * 输入来源：退款实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
