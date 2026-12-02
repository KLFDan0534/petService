package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理员创建优惠券模板的请求体；包含类型、门槛、折扣、库存、有效期与适用范围。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class CouponTemplateCreateRequestDTO {
    /**
     * 用途：优惠券名称
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：HARD：@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：非空
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→@Valid 400
     */
    @Schema(description = "优惠券名称")
    @NotBlank(message = "Coupon name cannot be empty")
    private String name_wsh;
    /**
     * 用途：优惠券类型
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：HARD：@NotBlank 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：amount（固定金额）/percent（折扣率）（来源：CouponServiceImpl.TYPE_AMOUNT / TYPE_PERCENT）
     * 约束：注解强制 + Service 后续校验
     * 非法处理：未知→400
     */
    @Schema(description = "优惠券类型")
    @NotBlank(message = "Coupon type cannot be empty")
    private String type_wsh;
    /**
     * 用途：使用门槛金额
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：HARD：@DecimalMin 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：@DecimalMin(0)；Service moneyOrZero
     * 约束：注解强制 + Service 后续校验
     * 非法处理：负→400
     */
    @Schema(description = "使用门槛金额")
    @DecimalMin(value = "0.00", message = "Threshold cannot be negative")
    private BigDecimal threshold_amount_wsh;
    /**
     * 用途：折扣金额
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "折扣金额")
    private BigDecimal discount_amount_wsh;
    /**
     * 用途：折扣率
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "折扣率")
    private BigDecimal discount_rate_wsh;
    /**
     * 用途：最大折扣金额
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "最大折扣金额")
    private BigDecimal max_discount_amount_wsh;
    /**
     * 用途：发放总数量
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "发放总数量")
    private Integer total_quantity_wsh;
    /**
     * 用途：每人限领数量
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "每人限领数量")
    private Integer per_user_limit_wsh;
    /**
     * 用途：有效期开始时间
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：HARD：@NotNull 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：非空且早于 valid_to
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺/非法→400
     */
    @Schema(description = "有效期开始时间")
    @NotNull(message = "Valid-from time cannot be empty")
    private LocalDateTime valid_from_wsh;
    /**
     * 用途：有效期结束时间
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：HARD：@NotNull 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：晚于 valid_from
     * 约束：注解强制 + Service 后续校验
     * 非法处理：非法→400
     */
    @Schema(description = "有效期结束时间")
    @NotNull(message = "Valid-to time cannot be empty")
    private LocalDateTime valid_to_wsh;
    /**
     * 用途：状态
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：0-禁用 / 1-启用（来源：CouponServiceImpl.STATUS_DISABLED / STATUS_ENABLED）
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400
     */
    @Schema(description = "状态")
    private Integer status_wsh;
    /**
     * 用途：适用范围类型
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：platform（全平台）/merchant（指定商家）（来源：CouponServiceImpl.normalizeScope）
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400
     */
    @Schema(description = "适用范围类型")
    private String scope_type_wsh;
    /**
     * 用途：商家ID
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：merchant 范围必填；platform 强制置 null
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：缺→400；platform 时被清空
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：备注
     * 输入来源：客户端 JSON（@Valid @RequestBody，CouponController.java:97）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "备注")
    private String remark_wsh;
}
