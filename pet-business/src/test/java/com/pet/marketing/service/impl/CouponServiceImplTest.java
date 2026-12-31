package com.pet.marketing.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.common.BusinessException;
import com.pet.marketing.entity.CouponTemplate;
import com.pet.marketing.entity.UserCoupon;
import com.pet.marketing.mapper.CouponTemplateMapper;
import com.pet.marketing.mapper.CouponUsageMapper;
import com.pet.marketing.mapper.UserCouponMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.system.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CouponServiceImplTest {
    private final CouponTemplateMapper templates = mock(CouponTemplateMapper.class);
    private final UserCouponMapper coupons = mock(UserCouponMapper.class);
    private final CouponUsageMapper usages = mock(CouponUsageMapper.class);
    private final NotificationService notificationService = mock(NotificationService.class);
    private final CouponServiceImpl service = new CouponServiceImpl(
            templates, coupons, usages, mock(UserMapper.class), new ObjectMapper(), notificationService);

    @Test
    void grantsTwoMembershipCouponsWithExpiryCappedByTemplate() {
        CouponTemplate template = template("membership");
        when(templates.selectById(42L)).thenReturn(template);
        when(templates.increaseIssuedQuantity(42L, 2)).thenReturn(1);
        when(coupons.insert(any(UserCoupon.class))).thenReturn(1);

        service.grantForMembership(7L, 42L, 2);
        ArgumentCaptor<Notification> notificationCaptor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(notificationCaptor.capture());
        assertEquals(7L, notificationCaptor.getValue().getUser_id_wsh());
        assertEquals("优惠券到账", notificationCaptor.getValue().getTitle_wsh());
        assertEquals("coupon", notificationCaptor.getValue().getType_wsh());
        assertTrue(notificationCaptor.getValue().getContent_wsh().contains("2 张"));

        ArgumentCaptor<UserCoupon> granted = ArgumentCaptor.forClass(UserCoupon.class);
        verify(coupons, times(2)).insert(granted.capture());
        for (UserCoupon coupon : granted.getAllValues()) {
            assertEquals(7L, coupon.getUser_id_wsh());
            assertEquals(42L, coupon.getTemplate_id_wsh());
            assertEquals("membership", coupon.getSource_wsh());
            assertEquals("available", coupon.getStatus_wsh());
            assertEquals(template.getValid_to_wsh(), coupon.getExpire_at_wsh());
        }
    }

    @Test
    void membershipGiftRejectsInvalidCountAndInsufficientStock() {
        when(templates.selectById(42L)).thenReturn(template("membership"));
        assertThrows(BusinessException.class, () -> service.grantForMembership(7L, 42L, 0));
        assertThrows(BusinessException.class, () -> service.grantForMembership(7L, 42L, 3));
        assertThrows(BusinessException.class, () -> service.grantForMembership(7L, 42L, 2));
        verifyNoInteractions(coupons);
    }

    @Test
    void membershipTemplateIsNotClaimableById() {
        when(templates.selectOne(any())).thenReturn(template("membership"));
        assertThrows(BusinessException.class, () -> service.claim(7L, 42L));
        verifyNoInteractions(coupons);
    }

    @Test
    void ordinaryCouponCanBeClaimedWithinLimit() {
        when(templates.selectOne(any())).thenReturn(template("platform"));
        when(templates.increaseIssuedQuantity(42L, 1)).thenReturn(1);
        when(coupons.insert(any(UserCoupon.class))).thenReturn(1);
        UserCoupon coupon = service.claim(7L, 42L);
        assertEquals("claim", coupon.getSource_wsh());
        when(coupons.selectList(any())).thenReturn(List.of(coupon));
        assertThrows(BusinessException.class, () -> service.claim(7L, 42L));
        verify(coupons).insert(any(UserCoupon.class));
    }

    @Test
    void fixedDiscountRequiresThresholdAndUnexpiredCoupon() {
        CouponTemplate template = template("membership");
        when(templates.selectById(42L)).thenReturn(template);
        UserCoupon coupon = coupon();
        when(coupons.selectById(9L)).thenReturn(coupon);
        assertThrows(BusinessException.class, () -> service.previewForOrder(7L, 9L, new BigDecimal("99.99"), 1L, null));
        assertEquals(new BigDecimal("90.00"), service.previewForOrder(7L, 9L, new BigDecimal("100"), 1L, null).getFinal_amount_wsh());
        coupon.setExpire_at_wsh(LocalDateTime.now().minusDays(1));
        assertThrows(BusinessException.class, () -> service.previewForOrder(7L, 9L, new BigDecimal("100"), 1L, null));
    }

    @Test
    void oldRefundCannotReturnCouponReusedOnAnotherOrder() {
        UserCoupon coupon = coupon();
        coupon.setOrder_id_wsh(11L);
        coupon.setStatus_wsh("used");
        when(coupons.selectById(9L)).thenReturn(coupon);
        service.returnCoupon(9L, 7L, 10L);
        verify(coupons, never()).returnToAvailable(anyLong(), anyLong(), anyLong());
        verifyNoInteractions(usages);
    }

    private UserCoupon coupon() {
        UserCoupon coupon = new UserCoupon();
        coupon.setId_wsh(9L);
        coupon.setTemplate_id_wsh(42L);
        coupon.setUser_id_wsh(7L);
        coupon.setStatus_wsh("available");
        return coupon;
    }

    private CouponTemplate template(String scope) {
        CouponTemplate template = new CouponTemplate();
        template.setId_wsh(42L);
        template.setType_wsh("amount");
        template.setScope_type_wsh(scope);
        template.setStatus_wsh(1);
        template.setThreshold_amount_wsh(new BigDecimal("100"));
        template.setDiscount_amount_wsh(BigDecimal.TEN);
        template.setValid_to_wsh(LocalDateTime.now().plusDays(10));
        return template;
    }
}
