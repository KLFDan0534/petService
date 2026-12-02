package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 券试算请求体；提供用户券与订单金额等参数供服务端试算抵扣效果。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点未加 {@code @Valid}，注解不生效，参数合法性实际由 Service 层校验。
 */
@Getter
@Setter
public class CouponQuoteRequestDTO {
    /**
     * 用途：用户优惠券ID
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:260）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：本人可用券；空返回无券结果
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400/404
     */
    @Schema(description = "用户优惠券ID")
    private Long user_coupon_id_wsh;
    /**
     * 用途：商家ID
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:260）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：用于券范围匹配
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：不匹配→不能使用券
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：服务ID
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:260）
     * 必填性：无校验；客户端传值被忽略（IGNORED）
     * 合法值：传入但 previewForOrder 未使用
     * 约束：无约束：客户端传值不参与任何计算
     * 非法处理：完全忽略（无校验、不参与计算）
     */
    @Schema(description = "服务ID")
    private Long service_id_wsh;
    /**
     * 用途：订单总金额
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:260）
     * 必填性：无强制注解；仅 trim/默认值兜底（SOFT）
     * 合法值：金额；null→0
     * 约束：仅长度/默认值兜底，无强制校验
     * 非法处理：null→0
     */
    @Schema(description = "订单总金额")
    private BigDecimal total_amount_wsh;
    /**
     * 用途：长住优惠金额
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:260）
     * 必填性：无强制注解；仅 trim/默认值兜底（SOFT）
     * 合法值：超过总额被截断为总额
     * 约束：仅长度/默认值兜底，无强制校验
     * 非法处理：null→0
     */
    @Schema(description = "长住优惠金额")
    private BigDecimal long_stay_discount_wsh;
}
