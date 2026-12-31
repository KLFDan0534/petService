package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
public class OrderQuoteDTO {
    @Schema(description = "送宠和接回的门店地址")
    private String merchant_address_wsh;
    /** 合法值：night/session/hour（服务端以服务记录为准） */
    @Schema(description = "计费单位（服务端权威值）")
    private String billing_unit_wsh;
    @Schema(description = "计费数量：night=夜数、session=1、hour=槽位数")
    private Integer quantity_wsh;
    @Schema(description = "单单位时长（分钟）：night=1440，session/hour=服务配置时长")
    private Integer duration_minutes_wsh;
    @Schema(description = "单价（每单位；night=每夜、session=每次、hour=每小时）")
    private BigDecimal unit_price_wsh;
    @Schema(description = "基础价（未减优惠）")
    private BigDecimal total_amount_wsh;
    @Schema(description = "优惠券抵扣")
    private BigDecimal coupon_discount_wsh;
    @Schema(description = "优惠合计")
    private BigDecimal discount_wsh;
    @Schema(description = "实付金额")
    private BigDecimal final_amount_wsh;
    @Schema(description = "服务开始日期（含）")
    private LocalDate start_date_wsh;
    @Schema(description = "最后服务日（含）")
    private LocalDate end_date_wsh;
    @Schema(description = "服务开始时刻")
    private LocalDateTime delivery_time_wsh;
    @Schema(description = "服务结束时刻")
    private LocalDateTime pickup_time_wsh;
    @Schema(description = "命中的优惠券ID")
    private Long coupon_id_wsh;
    @Schema(description = "预订夜数 N（仅 night 返回）")
    private Integer booked_nights_wsh;
    @Schema(description = "标准离店锚点：入住日 D + N 日 14:00")
    private LocalDateTime standard_checkout_at_wsh;
    @Schema(description = "默认接走时间：标准离店锚点 + 30 分钟")
    private LocalDateTime free_checkout_until_wsh;
}
