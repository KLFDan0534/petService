package com.pet.order.listener;

import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.event.OrderPaidEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderPaidNotifierTest {

    @Mock private MerchantMapper merchantMapper;
    @Mock private NotificationService notificationService;

    private OrderPaidNotifier notifier() {
        return new OrderPaidNotifier(merchantMapper, notificationService);
    }

    @Test
    void notifiesMerchantWhenOrderPaid() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(30L);
        merchant.setUser_id_wsh(40L);
        when(merchantMapper.selectById(30L)).thenReturn(merchant);

        notifier().onOrderPaid(new OrderPaidEvent(100L, 7L, 30L, "ORD-PAID-1", new BigDecimal("88.00")));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        Notification notification = captor.getValue();
        assertEquals(40L, notification.getUser_id_wsh());
        assertEquals(7L, notification.getSender_id_wsh());
        assertEquals("新订单已支付", notification.getTitle_wsh());
        assertTrue(notification.getContent_wsh().contains("ORD-PAID-1"));
        assertTrue(notification.getContent_wsh().contains("88.00"));
        assertEquals("order_paid", notification.getType_wsh());
        assertEquals(100L, notification.getRelated_id_wsh());
    }

    @Test
    void skipsWhenMerchantHasNoAccount() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(30L);
        when(merchantMapper.selectById(30L)).thenReturn(merchant);

        notifier().onOrderPaid(new OrderPaidEvent(100L, 7L, 30L, "ORD-PAID-1", new BigDecimal("88.00")));

        verify(notificationService, never()).create(any());
    }

    @Test
    void swallowsNotificationFailure() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(30L);
        merchant.setUser_id_wsh(40L);
        when(merchantMapper.selectById(30L)).thenReturn(merchant);
        when(notificationService.create(any(Notification.class))).thenThrow(new RuntimeException("db down"));

        assertDoesNotThrow(() -> notifier().onOrderPaid(
                new OrderPaidEvent(100L, 7L, 30L, "ORD-PAID-1", new BigDecimal("88.00"))));
    }
}
