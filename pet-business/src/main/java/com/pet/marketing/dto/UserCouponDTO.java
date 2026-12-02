package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户优惠券响应数据传输对象；由用户券实体与模板信息补齐组装。
 */
@Getter
@Setter
public class UserCouponDTO {
    /**
     * 用途：用户优惠券ID
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "用户优惠券ID")
    private Long id_wsh;
    /**
     * 用途：优惠券模板ID
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "优惠券模板ID")
    private Long template_id_wsh;
    /**
     * 用途：用户ID
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /**
     * 用途：使用状态
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：available/locked/used（来源：CouponServiceImpl.STATUS_AVAILABLE / LOCKED / USED）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "使用状态")
    private String status_wsh;
    /**
     * 用途：来源
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "来源")
    private String source_wsh;
    /**
     * 用途：使用订单ID
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "使用订单ID")
    private Long order_id_wsh;
    /**
     * 用途：使用订单编号
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "使用订单编号")
    private String order_no_wsh;
    /**
     * 用途：用户券实际抵扣金额
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端计算
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用
     */
    @Schema(description = "抵扣金额")
    private BigDecimal discount_amount_wsh;
    /**
     * 用途：过期时间
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "过期时间")
    private LocalDateTime expire_at_wsh;
    /**
     * 用途：领取时间
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "领取时间")
    private LocalDateTime created_at_wsh;
    /**
     * 用途：优惠券名称
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "优惠券名称")
    private String name_wsh;
    /**
     * 用途：优惠券类型
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：amount（固定金额）/percent（折扣率）（来源：CouponServiceImpl.TYPE_AMOUNT / TYPE_PERCENT）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "优惠券类型")
    private String type_wsh;
    /**
     * 用途：使用门槛金额
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "使用门槛金额")
    private BigDecimal threshold_amount_wsh;
    /**
     * 用途：模板折扣金额
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "模板折扣金额")
    private BigDecimal discount_amount_template_wsh;
    /**
     * 用途：折扣率
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "折扣率")
    private BigDecimal discount_rate_wsh;
    /**
     * 用途：最大折扣金额
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "最大折扣金额")
    private BigDecimal max_discount_amount_wsh;
    /**
     * 用途：适用范围类型
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：platform（全平台）/merchant（指定商家）（来源：CouponServiceImpl.normalizeScope）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "适用范围类型")
    private String scope_type_wsh;
    /**
     * 用途：商家ID
     * 输入来源：用户券实体+模板补齐
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
}
