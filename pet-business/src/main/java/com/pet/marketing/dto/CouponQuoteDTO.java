package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 券试算响应数据；由服务端返回券抵扣明细、出资方与金额构成。
 */
@Getter
@Setter
public class CouponQuoteDTO {
    /**
     * 用途：用户优惠券ID
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "用户优惠券ID")
    private Long user_coupon_id_wsh;
    /**
     * 用途：优惠券模板ID
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "优惠券模板ID")
    private Long template_id_wsh;
    /**
     * 用途：优惠券名称
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "优惠券名称")
    private String coupon_name_wsh;
    /**
     * 用途：订单总金额
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "订单总金额")
    private BigDecimal total_amount_wsh;
    /**
     * 用途：长住优惠金额
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "长住优惠金额")
    private BigDecimal long_stay_discount_wsh;
    /**
     * 用途：优惠券抵扣金额
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "优惠券抵扣金额")
    private BigDecimal coupon_discount_wsh;
    /**
     * 用途：平台补贴金额
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "平台补贴金额")
    private BigDecimal platform_subsidy_wsh;
    /**
     * 用途：结算金额
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "结算金额")
    private BigDecimal settlement_amount_wsh;
    /**
     * 用途：最终金额
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "最终金额")
    private BigDecimal final_amount_wsh;
    /**
     * 用途：出资方
     * 输入来源：券试算结果
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：platform（恒为平台出资；来源：CouponServiceImpl.FUNDING_PLATFORM）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "出资方")
    private String funding_party_wsh;
}
