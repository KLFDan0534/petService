package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理员发放优惠券的请求体；支持按用户、注册时间、累计消费、订单数、宠物数、最近下单时间与黑/白名单定向发放。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点未加 {@code @Valid}，注解不生效，参数合法性实际由 Service 层校验。
 */
@Getter
@Setter
public class CouponGrantRequestDTO {
    /**
     * 用途：用户ID
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：grantToUser 必填
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：空→400；用户不存在→404
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /**
     * 用途：发放数量
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无强制注解；仅 trim/默认值兜底（SOFT）
     * 合法值：空默认1；须>0
     * 约束：仅长度/默认值兜底，无强制校验
     * 非法处理：≤0→400
     */
    @Schema(description = "发放数量")
    private Integer quantity_wsh;
    /**
     * 用途：注册开始时间
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "注册开始时间")
    private LocalDateTime registered_from_wsh;
    /**
     * 用途：注册结束时间
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "注册结束时间")
    private LocalDateTime registered_to_wsh;
    /**
     * 用途：条件发券：最低累计消费
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无强制注解；Service 二次校验（LOGICAL），部分字段无校验（FREE）
     * 合法值：≥0；负数时整个请求静默返回0
     * 约束：Service 二次校验（归属/白名单/一致性校验）（部分字段 FREE 无校验）
     * 非法处理：负数→静默返回0（不报错）
     */
    @Schema(description = "最低累计消费金额")
    private BigDecimal min_total_spend_wsh;
    /**
     * 用途：条件发券：最低完成订单数
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无强制注解；Service 二次校验（LOGICAL），部分字段无校验（FREE）
     * 合法值：≥0
     * 约束：Service 二次校验（归属/白名单/一致性校验）（部分字段 FREE 无校验）
     * 非法处理：负数→静默返回0
     */
    @Schema(description = "最低完成订单数")
    private Integer min_order_count_wsh;
    /**
     * 用途：条件发券：最低宠物数
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无强制注解；Service 二次校验（LOGICAL），部分字段无校验（FREE）
     * 合法值：≥0
     * 约束：Service 二次校验（归属/白名单/一致性校验）（部分字段 FREE 无校验）
     * 非法处理：负数→静默返回0
     */
    @Schema(description = "最低宠物数")
    private Integer min_pet_count_wsh;
    /**
     * 用途：最近下单开始时间
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "最近下单开始时间")
    private LocalDateTime last_order_from_wsh;
    /**
     * 用途：最近下单结束时间
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "最近下单结束时间")
    private LocalDateTime last_order_to_wsh;
    /**
     * 用途：指定用户ID白名单
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "指定用户ID白名单")
    private List<Long> include_user_ids_wsh;
    /**
     * 用途：排除用户ID黑名单
     * 输入来源：客户端 JSON（@RequestBody 无 @Valid，CouponController.java:142,163,178）
     * 必填性：无校验（FREE）
     * 合法值：无限制
     * 约束：无长度/范围/白名单约束
     * 非法处理：无校验，原样使用/入库
     */
    @Schema(description = "排除用户ID黑名单")
    private List<Long> exclude_user_ids_wsh;
}
