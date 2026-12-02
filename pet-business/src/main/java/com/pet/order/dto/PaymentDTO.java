package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付数据传输对象
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Data
public class PaymentDTO {
    /**
     * 用途：支付ID
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "支付ID")
    private Long id_wsh;
    /**
     * 用途：订单ID
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：订单号
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单号")
    private String order_no_wsh;
    /**
     * 用途：支付单号
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "支付单号")
    private String pay_no_wsh;
    /**
     * 用途：支付金额
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "支付金额")
    private BigDecimal amount_wsh;
    /**
     * 用途：支付方式
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "支付方式")
    private String method_wsh;
    /**
     * 用途：支付用途：order=预付；night_overtime=晚接补费
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：order=下单预付 / night_overtime=晚接补费（来源：PaymentPurpose.ORDER / PaymentPurpose.NIGHT_OVERTIME）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "支付用途：order=预付；night_overtime=晚接补费")
    private String purpose_wsh;
    /**
     * 用途：支付状态
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：pending/success/failed（来源：schema.sql COMMENT；PaymentServiceImpl 仅写 pending/success，failed 无写入证据）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "支付状态")
    private String status_wsh;
    /**
     * 用途：支付时间
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "支付时间")
    private LocalDateTime paid_at_wsh;
    /**
     * 用途：创建时间
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    public Long getId() { return id_wsh; }

    public Long getOrderId() { return order_id_wsh; }

    public String getOrderNo() { return order_no_wsh; }

    public String getPayNo() { return pay_no_wsh; }

    public BigDecimal getAmount() { return amount_wsh; }

    public String getMethod() { return method_wsh; }

    public String getStatus() { return status_wsh; }
}
