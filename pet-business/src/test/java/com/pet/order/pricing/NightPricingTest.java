package com.pet.order.pricing;

import com.pet.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 按夜计费的金额和时间边界。 */
class NightPricingTest {

    private static final LocalDate D = LocalDate.of(2026, 6, 1);

    @Test
    void anchorsFollowCheckinDateAndNights() {
        assertEquals(LocalDateTime.of(2026, 6, 1, 14, 0), OrderPricing.checkinAnchor(D));
        assertEquals(LocalDateTime.of(2026, 6, 4, 14, 0), OrderPricing.standardCheckoutAt(D, 3));
        assertEquals(LocalDateTime.of(2026, 6, 4, 14, 30), OrderPricing.freeCheckoutUntil(D, 3));
        // 1 夜：次日 14:00 标准离店，14:30 免费截止
        assertEquals(LocalDateTime.of(2026, 6, 2, 14, 0), OrderPricing.standardCheckoutAt(D, 1));
        assertEquals(LocalDateTime.of(2026, 6, 2, 14, 30), OrderPricing.freeCheckoutUntil(D, 1));
    }

    @Test
    void invalidNightsRejected() {
        assertThrows(BusinessException.class, () -> OrderPricing.standardCheckoutAt(D, 0));
        assertThrows(BusinessException.class, () -> OrderPricing.standardCheckoutAt(D, -1));
    }

    @Test
    void hourRateUsesActualMinutes() {
        assertEquals(new BigDecimal("150.00"), OrderPricing.hourBase(new BigDecimal("100"), 3, 30));
    }
}
