package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 券折扣试算结果（面向用户端「创建订单」弹窗 CreateOrderDialog.vue 的优惠金额展示）。
 *
 * <p>展示用途：展示某张优惠券对订单的抵扣、平台补贴、结算与最终应付金额，以及下单留痕快照。
 * 由服务端计算组装（{@code CouponServiceImpl}，
 * pet-business/.../marketing/service/impl/CouponServiceImpl.java:397-411 用券、:909-917 无券空结果），
 * 为只读响应对象，客户端传值不生效。
 *
 * <p>金额字段均 2 位小数 HALF_UP；无券时 user_coupon_id_wsh/template_id_wsh/coupon_name_wsh 为 null，
 * 其余金额字段为 0.00，前端 CreateOrderDialog.vue:405,407-408 以 fmtAmount 展示。
 */
@Getter
@Setter
public class CouponDiscountResult {
    /**
     * 展示含义：本次使用的用户优惠券 ID（前端仅收集非 null 值随下单回传）。
     * 数据来源：{@code userCoupon.getId_wsh()}（:403）。
     * 计算/格式化：否。null 可能性：无券时 {@code emptyResult} 未 set → null（:909-917）；前端 CreateOrderDialog.vue:78 仅收集非 null 值。
     */
    @Schema(description = "用户优惠券ID")
    private Long user_coupon_id_wsh;
    /**
     * 展示含义：券模板 ID。数据来源：{@code template.getId_wsh()}（:404）。
     * 计算/格式化：否。null 可能性：无券时 null。
     */
    @Schema(description = "优惠券模板ID")
    private Long template_id_wsh;
    /**
     * 展示含义：优惠券名称。数据来源：{@code template.getName_wsh()}（:405）。
     * 计算/格式化：否。null 可能性：无券时 null。
     */
    @Schema(description = "优惠券名称")
    private String coupon_name_wsh;
    /**
     * 展示含义：该券对本单的抵扣金额（元）。
     * 数据来源：{@code calculateCouponDiscount}（:397,925-946，满减/折扣取小并封顶）。
     * 计算/格式化：是，服务端按券规则计算，2 位小数 HALF_UP。
     * null 可能性：非 null（无券 0.00，:911）；前端 CreateOrderDialog.vue:405 以 fmtAmount 展示。
     */
    @Schema(description = "优惠券抵扣金额")
    private BigDecimal coupon_discount_wsh;
    /**
     * 展示含义：平台补贴金额（元）。
     * 数据来源：当前实现直接等于 {@code couponDiscount}（:407）；无券 0.00（:912）。
     * 计算/格式化：是，派生自券抵扣额。null 可能性：非 null；前端 CreateOrderDialog.vue:407 展示。
     */
    @Schema(description = "平台补贴金额")
    private BigDecimal platform_subsidy_wsh;
    /**
     * 展示含义：优惠抵扣前的结算金额（元）。
     * 数据来源：{@code settlementAmount}（:408）；无券时 {@code setScale(2)}（:913）。
     * 计算/格式化：是，服务端结算口径（调用方 moneyOrZero 兜底，注释 :907）。null 可能性：非 null。
     */
    @Schema(description = "结算金额")
    private BigDecimal settlement_amount_wsh;
    /**
     * 展示含义：最终应付金额（元）= 结算金额 - 券抵扣，负数兜底 0。
     * 数据来源：{@code settlementAmount - couponDiscount}（:398-402,409）；无券 :914。
     * 计算/格式化：是，服务端计算并 2 位小数。null 可能性：非 null；前端 CreateOrderDialog.vue:408 展示。
     */
    @Schema(description = "最终金额")
    private BigDecimal final_amount_wsh;
    /**
     * 展示含义：优惠快照（JSON 串），下单时写入订单留痕。
     * 数据来源：{@code toSnapshot(...)}（:410）；无券时固定 {@code "{}"}（:915）。
     * 计算/格式化：是，服务端序列化为 JSON 串。null 可能性：非 null；前端未消费。
     */
    @Schema(description = "优惠快照")
    private String snapshot_wsh;
}
