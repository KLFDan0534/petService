package com.pet.admin;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pet.boarding.service.KeeperService;
import com.pet.common.BusinessException;
import com.pet.common.OrderStatus;
import com.pet.common.RefundStatus;
import com.pet.finance.service.AccountingService;
import com.pet.order.dto.RefundDTO;
import com.pet.order.entity.PetOrder;
import com.pet.order.entity.Refund;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.mapper.RefundMapper;
import com.pet.order.service.impl.RefundServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderRefundStatusTest {

    @Mock private RefundMapper refundMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private KeeperService keeperService;
    @Mock private AccountingService accountingService;
    @Mock private com.pet.mq.MessageSender messageSender;
    @Mock private com.pet.operation.service.NotificationService notificationService;

    @Test
    void createRefundDirectlyCompletesUnreceivedConfirmedOrder() {
        PetOrder order = order(OrderStatus.CONFIRMED);
        when(orderMapper.selectByOrderNoForUpdate("ORD_REFUND")).thenReturn(order);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(refundMapper.update(any(Refund.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(accountingService.systemUserId()).thenReturn(0L);
        doAnswer(invocation -> {
            Refund inserted = invocation.getArgument(0);
            inserted.setId_wsh(55L);
            return 1;
        }).when(refundMapper).insert(any(Refund.class));

        Refund refund = service().createRefund(7L, "ORD_REFUND", "change plan");

        assertEquals(RefundStatus.COMPLETED, refund.getStatus_wsh());
        assertEquals(OrderStatus.REFUNDED, order.getStatus_wsh());
        assertEquals(OrderStatus.CONFIRMED, refund.getOrder_status_before_refund_wsh());
        verify(accountingService).transfer(
                eq(0L), eq(7L), eq(new BigDecimal("12.30")), eq("refund"),
                eq(100L), eq("refund"), eq("55"), eq("refund:complete:55"),
                eq("订单退款 - ORD_REFUND"));
        verify(refundMapper, times(2)).update(any(Refund.class), any(LambdaUpdateWrapper.class));
        verify(orderMapper, times(2)).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
        // 退款成功后通过 MQ 异步通知用户（直接退款同样触发）
        verify(messageSender).sendOrderRefund("55");
        // 用户发起退款后通过 MQ 通知商家（谁、哪笔订单、金额、原因）
        verify(messageSender).sendOrderRefundApply("55");
    }

    @Test
    void createRefundForReceivedOrderWaitsForAdminAudit() {
        PetOrder order = order(OrderStatus.RECEIVED);
        order.setReceived_at_wsh(LocalDateTime.now().minusMinutes(10));
        when(orderMapper.selectByOrderNoForUpdate("ORD_REFUND")).thenReturn(order);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        doAnswer(invocation -> {
            Refund inserted = invocation.getArgument(0);
            inserted.setId_wsh(56L);
            return 1;
        }).when(refundMapper).insert(any(Refund.class));

        Refund refund = service().createRefund(7L, "ORD_REFUND", "pet got sick");

        assertEquals(OrderStatus.REFUNDING, order.getStatus_wsh());
        assertEquals(OrderStatus.RECEIVED, refund.getOrder_status_before_refund_wsh());
        assertEquals(RefundStatus.PENDING, refund.getStatus_wsh());
        verify(orderMapper).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
        verify(refundMapper).insert(refund);
        verify(accountingService, never()).transfer(anyLong(), anyLong(), any(), any(), any(), any(), any(), any(), any());
        verify(messageSender, never()).sendOrderRefund(any());
        verify(messageSender).sendOrderRefundApply("56");
    }

    @Test
    void approveRefundCompletesImmediatelyInSameTransaction() {
        Refund refund = new Refund();
        refund.setId_wsh(8L);
        refund.setOrder_id_wsh(100L);
        refund.setOrder_no_wsh("ORD_REFUND");
        refund.setAmount_wsh(new BigDecimal("12.30"));
        refund.setStatus_wsh(RefundStatus.PENDING);
        PetOrder order = order(OrderStatus.REFUNDING);
        order.setKeeper_id_wsh(20L);
        order.setReceived_at_wsh(LocalDateTime.now());
        when(refundMapper.selectById(8L)).thenReturn(refund);
        when(orderMapper.selectById(100L)).thenReturn(order);
        when(refundMapper.update(any(Refund.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(accountingService.systemUserId()).thenReturn(0L);

        service().approveRefund(8L);
        verify(keeperService).refreshCurrentPets(20L);

        assertEquals(RefundStatus.COMPLETED, refund.getStatus_wsh());
        assertEquals(OrderStatus.REFUNDED, order.getStatus_wsh());
        verify(accountingService).transfer(
                eq(0L), eq(7L), eq(new BigDecimal("12.30")), eq("refund"),
                eq(100L), eq("refund"), eq("8"), eq("refund:complete:8"),
                eq("订单退款 - ORD_REFUND"));
        verify(refundMapper, times(2)).update(any(Refund.class), any(LambdaUpdateWrapper.class));
        verify(orderMapper).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
        verify(messageSender).sendOrderRefund("8");
    }

    @Test
    void approveRefundCompletesLegacyApprovedRefund() {
        Refund refund = new Refund();
        refund.setId_wsh(9L);
        refund.setOrder_id_wsh(100L);
        refund.setOrder_no_wsh("ORD_REFUND");
        refund.setAmount_wsh(new BigDecimal("12.30"));
        refund.setStatus_wsh(RefundStatus.APPROVED);
        PetOrder order = order(OrderStatus.REFUNDING);
        when(refundMapper.selectById(9L)).thenReturn(refund);
        when(orderMapper.selectById(100L)).thenReturn(order);
        when(refundMapper.update(any(Refund.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(accountingService.systemUserId()).thenReturn(0L);

        service().approveRefund(9L);

        assertEquals(RefundStatus.COMPLETED, refund.getStatus_wsh());
        assertEquals(OrderStatus.REFUNDED, order.getStatus_wsh());
        verify(refundMapper).update(any(Refund.class), any(LambdaUpdateWrapper.class));
        verify(messageSender).sendOrderRefund("9");
    }

    @Test
    void approveRefundRejectsAlreadyCompletedRefund() {
        Refund refund = new Refund();
        refund.setId_wsh(10L);
        refund.setStatus_wsh(RefundStatus.COMPLETED);
        when(refundMapper.selectById(10L)).thenReturn(refund);

        BusinessException ex = assertThrows(BusinessException.class, () -> service().approveRefund(10L));

        assertEquals(400, ex.getCode());
        verify(accountingService, never()).transfer(anyLong(), anyLong(), any(), any(), any(), any(), any(), any(), any());
        verify(messageSender, never()).sendOrderRefund(any());
    }

    @Test
    void createRefundForOrderWithReceivedTimestampWaitsForAdminAudit() {
        PetOrder order = order(OrderStatus.CONFIRMED);
        order.setReceived_at_wsh(LocalDateTime.now().minusMinutes(5));
        when(orderMapper.selectByOrderNoForUpdate("ORD_REFUND")).thenReturn(order);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);

        Refund refund = service().createRefund(7L, "ORD_REFUND", "already handed over");

        assertEquals(RefundStatus.PENDING, refund.getStatus_wsh());
        assertEquals(OrderStatus.REFUNDING, order.getStatus_wsh());
        verify(accountingService, never()).transfer(anyLong(), anyLong(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void rejectRefundRestoresStoredPreviousOrderStatus() {
        Refund refund = new Refund();
        refund.setId_wsh(1L);
        refund.setOrder_id_wsh(100L);
        refund.setStatus_wsh(RefundStatus.PENDING);
        refund.setOrder_status_before_refund_wsh(OrderStatus.RECEIVED);

        PetOrder order = order(OrderStatus.REFUNDING);
        when(refundMapper.selectById(1L)).thenReturn(refund);
        when(orderMapper.selectById(100L)).thenReturn(order);
        when(refundMapper.update(any(Refund.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);

        service().rejectRefund(1L, "门店当天无法接待，建议改期");

        assertEquals(RefundStatus.REJECTED, refund.getStatus_wsh());
        assertEquals(OrderStatus.RECEIVED, order.getStatus_wsh());
        verify(refundMapper).update(any(Refund.class), any(LambdaUpdateWrapper.class));
        verify(orderMapper).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
    }

    @Test
    void merchantCanReportRejectReasonForOwnPendingRefund() {
        Refund refund = new Refund();
        refund.setId_wsh(3L);
        refund.setOrder_id_wsh(100L);
        refund.setStatus_wsh(RefundStatus.PENDING);
        PetOrder order = order(OrderStatus.REFUNDING);
        order.setMerchant_id_wsh(9L);
        when(refundMapper.selectById(3L)).thenReturn(refund);
        when(orderMapper.selectById(100L)).thenReturn(order);
        when(refundMapper.update(any(Refund.class), any(LambdaUpdateWrapper.class))).thenReturn(1);

        service().submitMerchantRejectReason(9L, 3L, " 宠物已入住，已开始照护 ");

        assertEquals("宠物已入住，已开始照护", refund.getMerchant_reason_wsh());
        assertEquals(RefundStatus.PENDING, refund.getStatus_wsh());
        verify(refundMapper).update(any(Refund.class), any(LambdaUpdateWrapper.class));
    }

    @Test
    void merchantCannotReportReasonForAnotherMerchantsOrder() {
        Refund refund = new Refund();
        refund.setId_wsh(3L);
        refund.setOrder_id_wsh(100L);
        refund.setStatus_wsh(RefundStatus.PENDING);
        PetOrder order = order(OrderStatus.REFUNDING);
        order.setMerchant_id_wsh(9L);
        when(refundMapper.selectById(3L)).thenReturn(refund);
        when(orderMapper.selectById(100L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service().submitMerchantRejectReason(10L, 3L, "非本店订单"));
        assertEquals(403, ex.getCode());
        verify(refundMapper, never()).update(any(Refund.class), any(LambdaUpdateWrapper.class));
    }

    @Test
    void merchantCannotReportReasonAfterRefundHandled() {
        Refund refund = new Refund();
        refund.setId_wsh(3L);
        refund.setStatus_wsh(RefundStatus.APPROVED);
        when(refundMapper.selectById(3L)).thenReturn(refund);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service().submitMerchantRejectReason(9L, 3L, "已审核通过后不能再上报"));
        assertEquals(400, ex.getCode());
    }

    @Test
    void refundDtoIncludesMerchantReasonAndCurrentOrderStatus() {
        Refund refund = new Refund();
        refund.setId_wsh(1L);
        refund.setOrder_id_wsh(100L);
        refund.setMerchant_reason_wsh("宠物已入住");
        refund.setOrder_status_before_refund_wsh(OrderStatus.RECEIVED);
        PetOrder order = order(OrderStatus.REFUNDING);
        when(orderMapper.selectById(100L)).thenReturn(order);

        RefundDTO dto = service().toDTO(refund);

        assertEquals("宠物已入住", dto.getMerchant_reason_wsh());
        assertEquals(OrderStatus.REFUNDING, dto.getOrder_status_wsh());
        assertEquals(OrderStatus.RECEIVED, dto.getOrder_status_before_refund_wsh());
    }

    private RefundServiceImpl service() {
        return new RefundServiceImpl(refundMapper, orderMapper, accountingService, messageSender, notificationService, keeperService);
    }

    private PetOrder order(String status) {
        PetOrder order = new PetOrder();
        order.setId_wsh(100L);
        order.setOwner_id_wsh(7L);
        order.setOrder_no_wsh("ORD_REFUND");
        order.setStatus_wsh(status);
        order.setFinal_amount_wsh(new BigDecimal("12.30"));
        return order;
    }
}
