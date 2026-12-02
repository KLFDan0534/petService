package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 【价格预览请求】
 *
 * 业务作用：
 * 与下单请求同构，但不要求紧急联系人等「只有落单才需要」的字段，供前端在选择时间/宠物/
 * 优惠券的过程中实时询价。
 *
 * 设计约束：
 * 字段名必须与 {@link OrderCreateRequestDTO} 保持一致，服务端用 BeanUtils 直接拷贝，
 * 从而保证「预览用的参数」与「下单用的参数」是同一批字段，不会出现预览走 A 字段、
 * 下单走 B 字段的错位。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class OrderPreviewRequestDTO {
    /**
     * 用途：宠物ID（必须属于当前用户）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：HARD：@NotNull 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：本人宠物
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→400
     */
    @Schema(description = "宠物ID（必须属于当前用户）")
    @NotNull(message = "宠物ID不能为空")
    private Long pet_id_wsh;
    /**
     * 用途：商家ID（兼容字段；商家由服务端根据服务派生）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：须等于服务归属商家
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：不一致→400
     */
    @Schema(description = "商家ID（兼容字段；商家由服务端根据服务派生）")
    private Long merchant_id_wsh;
    /**
     * 用途：服务ID
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：HARD：@NotNull 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：可下单服务
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→400
     */
    @Schema(description = "服务ID")
    @NotNull(message = "服务ID不能为空")
    private Long service_id_wsh;
    /**
     * 用途：服务版本（可选；有值时校验版本是否已变化）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：与当前版本一致；空跳过
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：不一致→PRICE_CHANGED 400
     */
    @Schema(description = "服务版本（可选；有值时校验版本是否已变化）")
    private String service_version_wsh;
    /**
     * 用途：客户端期望的单价（可选；有值时校验价格是否已变更）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：等于服务单价；空跳过
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：不一致→PRICE_CHANGED 400
     */
    @Schema(description = "客户端期望的单价（可选；有值时校验价格是否已变更）")
    private BigDecimal expected_unit_price_wsh;
    /**
     * 用途：用户优惠券ID（可选；有值时预览该券的抵扣效果）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：本人可用券
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400/404
     */
    @Schema(description = "用户优惠券ID（可选；有值时预览该券的抵扣效果）")
    private Long user_coupon_id_wsh;
    /**
     * 用途：开始日期（night 模式必填）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：night 必填且=送达日
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：缺/不一致→400
     */
    @Schema(description = "开始日期（night 模式必填）")
    private LocalDate start_date_wsh;
    /**
     * 用途：结束日期（night 模式必填；最后一个服务日，含当日）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：night=入住日+夜数
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：不一致→400
     */
    @Schema(description = "结束日期（night 模式必填；最后一个服务日，含当日）")
    private LocalDate end_date_wsh;
    /**
     * 用途：服务开始时间（session/hour 模式必填）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：session/hour 必填且晚于当前
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：缺/已过→400
     */
    @Schema(description = "服务开始时间（session/hour 模式必填）")
    private LocalDateTime start_time_wsh;
    /**
     * 用途：客户端提交的服务结束时间（可选；仅做一致性校验）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：等于服务端计算结束时刻
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：不一致→400
     */
    @Schema(description = "客户端提交的服务结束时间（可选；仅做一致性校验）")
    private LocalDateTime end_time_wsh;
    /**
     * 用途：仅 night/session/hour，服务端以服务记录为准
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：night/session/hour（服务端以服务记录为准）
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400
     */
    @Schema(description = "仅 night/session/hour，服务端以服务记录为准")
    @Size(max = 20, message = "计费单位不能超过20个字符")
    private String billing_unit_wsh;
    /**
     * 用途：计费数量（可选；night=夜数、session=1、hour=槽位数）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：session=1；hour≥1
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400
     */
    @Schema(description = "计费数量（可选；night=夜数、session=1、hour=槽位数）")
    private Integer quantity_wsh;
    /**
     * 用途：服务开始时间/送达时间（night 模式使用）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：night 送达时间须合法
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400
     */
    @Schema(description = "服务开始时间/送达时间（night 模式使用）")
    private LocalDateTime delivery_time_wsh;
    /**
     * 用途：服务结束时间/接回时间（night 模式使用）
     * 输入来源：客户端 JSON（@Valid @RequestBody，OrderController.java:411）
     * 必填性：无强制注解；Service 二次校验（LOGICAL）
     * 合法值：night 接走时间须合法
     * 约束：Service 二次校验（归属/白名单/一致性校验）
     * 非法处理：非法→400
     */
    @Schema(description = "服务结束时间/接回时间（night 模式使用）")
    private LocalDateTime pickup_time_wsh;
}
