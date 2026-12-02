package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券模板响应数据传输对象；由券模板实体组装。
 */
@Getter
@Setter
public class CouponTemplateDTO {
    /**
     * 用途：优惠券模板ID
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "优惠券模板ID")
    private Long id_wsh;
    /**
     * 用途：优惠券名称
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "优惠券名称")
    private String name_wsh;
    /**
     * 用途：优惠券类型
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：amount（固定金额）/percent（折扣率）（来源：CouponServiceImpl.TYPE_AMOUNT / TYPE_PERCENT）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "优惠券类型")
    private String type_wsh;
    /**
     * 用途：使用门槛金额
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "使用门槛金额")
    private BigDecimal threshold_amount_wsh;
    /**
     * 用途：折扣金额
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "折扣金额")
    private BigDecimal discount_amount_wsh;
    /**
     * 用途：折扣率
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "折扣率")
    private BigDecimal discount_rate_wsh;
    /**
     * 用途：最大折扣金额
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "最大折扣金额")
    private BigDecimal max_discount_amount_wsh;
    /**
     * 用途：发放总数量
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "发放总数量")
    private Integer total_quantity_wsh;
    /**
     * 用途：已发放数量
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "已发放数量")
    private Integer issued_quantity_wsh;
    /**
     * 用途：每人限领数量
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "每人限领数量")
    private Integer per_user_limit_wsh;
    /**
     * 用途：有效期开始时间
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "有效期开始时间")
    private LocalDateTime valid_from_wsh;
    /**
     * 用途：有效期结束时间
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "有效期结束时间")
    private LocalDateTime valid_to_wsh;
    /**
     * 用途：状态
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：0-禁用 / 1-启用（来源：CouponServiceImpl.STATUS_DISABLED / STATUS_ENABLED）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "状态")
    private Integer status_wsh;
    /**
     * 用途：适用范围类型
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：platform（全平台）/merchant（指定商家）（来源：CouponServiceImpl.normalizeScope）
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "适用范围类型")
    private String scope_type_wsh;
    /**
     * 用途：商家ID
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：创建人ID
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "创建人ID")
    private Long created_by_wsh;
    /**
     * 用途：备注
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "备注")
    private String remark_wsh;
    /**
     * 用途：创建时间
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    /**
     * 用途：更新时间
     * 输入来源：券模板实体
     * 必填性：不适用（服务端生成/响应字段，客户端传值不生效）
     * 合法值：服务端生成/派生
     * 约束：无客户端约束；响应字段完全由服务端组装
     * 非法处理：不适用（响应字段，客户端赋值不生效）
     */
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
