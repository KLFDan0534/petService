package com.pet.order.pricing;

import com.pet.common.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** 小时服务按实际分钟计费，按夜预约以入住日期推导默认交接时间。 */
public final class OrderPricing {

    private OrderPricing() {
    }

    // 按小时 HOUR

    /** 小时的分钟数：单价语义是「每小时」，所有折算都以它为分母。 */
    public static final int HOUR_MINUTES = 60;

    /**
     * 按小时服务的基础价：单价 × (数量 × 单位分钟数) ÷ 60，仅在最后一步 HALF_UP 保留两位。
     * <p>
     * 为什么不能直接「单价 × 数量」：服务可以把一个计费单位配成 30 分钟（半小时粒度），
     * 此时 3 个单位 = 90 分钟 = 1.5 小时，直接乘数量会按 3 小时收钱，多收一倍。
     * <p>
     * 单位分钟数是 60 的整数倍时，本式与「单价 × 小时数」完全等价（除法精确，仅补零）。
     *
     * @param unitPrice       每小时单价
     * @param quantity        计费单位个数
     * @param durationMinutes 一个计费单位的分钟数（30/60/90/120…）
     * @return 基础价，两位小数
     */
    public static BigDecimal hourBase(BigDecimal unitPrice, int quantity, int durationMinutes) {
        BigDecimal price = unitPrice == null ? BigDecimal.ZERO : unitPrice;
        long totalMinutes = (long) quantity * durationMinutes;
        return price.multiply(BigDecimal.valueOf(totalMinutes))
                .divide(BigDecimal.valueOf(HOUR_MINUTES), 2, RoundingMode.HALF_UP);
    }

    // 按夜 NIGHT


    /** 入住锚点时刻：入住日 D 的 14:00。 */
    public static final LocalTime CHECKIN_ANCHOR_TIME = LocalTime.of(14, 0);

    /** 默认接走时间为标准交接时间后 30 分钟。 */
    public static final int CHECKOUT_GRACE_MINUTES = 30;

    /** 入住锚点 I：入住日 D 的 14:00。 */
    public static LocalDateTime checkinAnchor(LocalDate checkinDate) {
        return checkinDate == null ? null : checkinDate.atTime(CHECKIN_ANCHOR_TIME);
    }

    /**
     * 标准离店锚点 O：D+N 日 14:00。
     * <p>
     */
    public static LocalDateTime standardCheckoutAt(LocalDate checkinDate, int nights) {
        requireNights(nights);
        return checkinAnchor(checkinDate).plusDays(nights);
    }

    /** 默认接走时间 G：O + 30 分钟。 */
    public static LocalDateTime freeCheckoutUntil(LocalDate checkinDate, int nights) {
        return standardCheckoutAt(checkinDate, nights).plusMinutes(CHECKOUT_GRACE_MINUTES);
    }
    private static void requireNights(int nights) {
        if (nights < 1) {
            throw new BusinessException(400, "预订夜数必须为正整数");
        }
    }

}
