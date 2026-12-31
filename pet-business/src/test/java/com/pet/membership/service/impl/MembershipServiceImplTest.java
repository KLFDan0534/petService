package com.pet.membership.service.impl;

import com.pet.common.BusinessException;
import com.pet.finance.mapper.TransactionMapper;
import com.pet.finance.service.AccountingService;
import com.pet.marketing.service.CouponService;
import com.pet.membership.dto.MembershipPurchaseRequestDTO;
import com.pet.membership.dto.UserMembershipDTO;
import com.pet.membership.entity.MemberPlan;
import com.pet.membership.entity.UserMembership;
import com.pet.membership.mapper.MemberPlanMapper;
import com.pet.membership.mapper.UserMembershipMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.system.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MembershipServiceImplTest {

    @Mock private UserMembershipMapper userMembershipMapper;
    @Mock private MemberPlanMapper memberPlanMapper;
    @Mock private CouponService couponService;
    @Mock private AccountingService accountingService;
    @Mock private UserService userService;
    @Mock private TransactionMapper transactionMapper;
    @Mock private TransactionTemplate transactionTemplate;
    @Mock private NotificationService notificationService;

    private MembershipServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MembershipServiceImpl(userMembershipMapper, memberPlanMapper, couponService,
                accountingService, userService, transactionMapper, transactionTemplate, notificationService);
    }

    @Test
    void getCurrentMembershipReturnsInactiveWhenUserHasNoMembership() {
        when(userMembershipMapper.selectOne(any())).thenReturn(null);

        UserMembershipDTO dto = service.getCurrentMembership(7L);

        assertEquals(7L, dto.getUser_id_wsh());
        assertEquals("inactive", dto.getStatus_wsh());
        assertFalse(dto.getActive_wsh());
        assertEquals(0L, dto.getRemaining_days_wsh());
    }

    @Test
    void getCurrentMembershipRefreshesExpiredActiveMembership() {
        UserMembership membership = activeMembership();
        membership.setExpires_at_wsh(LocalDateTime.now().minusMinutes(1));
        when(userMembershipMapper.selectOne(any())).thenReturn(membership);
        when(userMembershipMapper.update(any(UserMembership.class), any())).thenReturn(1);
        when(memberPlanMapper.selectById(8L)).thenReturn(activePlan());

        UserMembershipDTO dto = service.getCurrentMembership(7L);

        assertEquals("expired", dto.getStatus_wsh());
        assertFalse(dto.getActive_wsh());
        ArgumentCaptor<UserMembership> captor = ArgumentCaptor.forClass(UserMembership.class);
        verify(userMembershipMapper).update(captor.capture(), any());
        assertEquals("expired", captor.getValue().getStatus_wsh());
        ArgumentCaptor<Notification> notificationCaptor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(notificationCaptor.capture());
        assertEquals(7L, notificationCaptor.getValue().getUser_id_wsh());
        assertEquals("会员已到期", notificationCaptor.getValue().getTitle_wsh());
        assertEquals("membership", notificationCaptor.getValue().getType_wsh());
    }

    @Test
    void listMembershipsForAdminRejectsUnsupportedStatus() {
        assertThrows(BusinessException.class, () -> service.listMembershipsForAdmin("paid"));

        verify(userMembershipMapper, never()).selectList(any());
    }

    @Test
    void purchaseDeductsBalanceActivatesMembershipAndGrantsCoupon() {
        MemberPlan plan = activePlan();
        plan.setCode_wsh("GOLD_MONTH");
        plan.setLevel_wsh(2);
        plan.setStatus_wsh(1);
        plan.setDuration_days_wsh(30);
        plan.setPrice_wsh(new BigDecimal("20.00"));
        plan.setCoupon_template_id_wsh(42L);
        plan.setCoupon_count_wsh(1);
        when(memberPlanMapper.selectById(8L)).thenReturn(plan);
        when(transactionMapper.selectCount(any())).thenReturn(0L);
        when(accountingService.systemUserId()).thenReturn(1L);
        when(transactionTemplate.execute(any())).thenAnswer(invocation ->
                ((TransactionCallback<?>) invocation.getArgument(0)).doInTransaction(null));
        // 第一次 selectOne 查现有会员（没有），第二次是开通后回读会员状态
        when(userMembershipMapper.selectOne(any())).thenReturn(null, activeMembership());

        MembershipPurchaseRequestDTO request = new MembershipPurchaseRequestDTO();
        request.setPlan_id_wsh(8L);
        request.setPayment_password_wsh("123456");
        request.setRequest_id_wsh("req-1");

        UserMembershipDTO dto = service.purchase(7L, request);

        assertTrue(dto.getActive_wsh());
        verify(userService).verifyPaymentPassword(7L, "123456");
        verify(accountingService).debit(eq(7L), eq(new BigDecimal("20.00")), eq("membership_payment"), isNull(),
                eq("membership_purchase"), anyString(), anyString(), anyString(), isNull());
        verify(accountingService).credit(eq(1L), eq(new BigDecimal("20.00")), eq("membership_payment"), isNull(),
                eq("membership_purchase"), anyString(), anyString(), anyString());
        ArgumentCaptor<UserMembership> captor = ArgumentCaptor.forClass(UserMembership.class);
        verify(userMembershipMapper).insert(captor.capture());
        UserMembership saved = captor.getValue();
        assertEquals("active", saved.getStatus_wsh());
        assertEquals("purchase", saved.getSource_wsh());
        assertEquals(8L, saved.getPlan_id_wsh());
        assertEquals(2, saved.getLevel_wsh());
        assertTrue(saved.getExpires_at_wsh().isAfter(LocalDateTime.now().plusDays(29)));
        verify(couponService).grantForMembership(7L, 42L, 1);
    }

    @Test
    void purchaseWithSameRequestIdIsIdempotent() {
        MemberPlan plan = activePlan();
        plan.setStatus_wsh(1);
        plan.setDuration_days_wsh(30);
        plan.setPrice_wsh(new BigDecimal("20.00"));
        plan.setCoupon_template_id_wsh(42L);
        plan.setCoupon_count_wsh(1);
        when(memberPlanMapper.selectById(8L)).thenReturn(plan);
        when(transactionMapper.selectCount(any())).thenReturn(1L);
        when(userMembershipMapper.selectOne(any())).thenReturn(activeMembership());

        MembershipPurchaseRequestDTO request = new MembershipPurchaseRequestDTO();
        request.setPlan_id_wsh(8L);
        request.setPayment_password_wsh("123456");
        request.setRequest_id_wsh("req-1");

        UserMembershipDTO dto = service.purchase(7L, request);

        assertTrue(dto.getActive_wsh());
        verify(accountingService, never()).debit(anyLong(), any(), anyString(), any(), anyString(), anyString(),
                anyString(), anyString(), any());
        verify(couponService, never()).grantForMembership(anyLong(), anyLong(), eq(1));
    }

    private UserMembership activeMembership() {
        UserMembership membership = new UserMembership();
        membership.setId_wsh(200L);
        membership.setUser_id_wsh(7L);
        membership.setPlan_id_wsh(8L);
        membership.setPlan_code_wsh("GOLD_MONTH");
        membership.setLevel_wsh(2);
        membership.setStatus_wsh("active");
        membership.setStarted_at_wsh(LocalDateTime.now().minusDays(30));
        membership.setExpires_at_wsh(LocalDateTime.now().plusDays(10));
        return membership;
    }

    private MemberPlan activePlan() {
        MemberPlan plan = new MemberPlan();
        plan.setId_wsh(8L);
        plan.setName_wsh("Gold Month");
        return plan;
    }
}
