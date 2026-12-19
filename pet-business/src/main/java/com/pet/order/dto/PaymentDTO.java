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
    @Schema(description = "支付ID")
    private Long id_wsh;
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    @Schema(description = "订单号")
    private String order_no_wsh;
    @Schema(description = "支付单号")
    private String pay_no_wsh;
    @Schema(description = "支付金额")
    private BigDecimal amount_wsh;
    @Schema(description = "支付方式")
    private String method_wsh;
    /**
     * 输入来源：支付实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    private String purpose_wsh;
    @Schema(description = "支付状态")
    private String status_wsh;
    @Schema(description = "支付时间")
    private LocalDateTime paid_at_wsh;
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
