package com.pet.order.listener;

import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.event.OrderSettledEvent;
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
class OrderSettledNotifierTest {

    @Mock private NotificationService notificationService;

    private OrderSettledNotifier notifier() {
        return new OrderSettledNotifier(notificationService);
    }

    @Test
    void notifiesMerchantWhenSettlementSucceeds() {
        notifier().onOrderSettled(new OrderSettledEvent(100L, 77L, "ORD-SETTLE-1", new BigDecimal("180.00")));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        Notification notification = captor.getValue();
        assertEquals(77L, notification.getUser_id_wsh());
        assertEquals("订单结算到账", notification.getTitle_wsh());
        assertTrue(notification.getContent_wsh().contains("ORD-SETTLE-1"));
        assertTrue(notification.getContent_wsh().contains("180.00"));
        assertEquals("settlement", notification.getType_wsh());
        assertEquals(100L, notification.getRelated_id_wsh());
    }

    @Test
    void skipsZeroOrMissingAmount() {
        notifier().onOrderSettled(new OrderSettledEvent(100L, 77L, "ORD-SETTLE-1", BigDecimal.ZERO));
        notifier().onOrderSettled(new OrderSettledEvent(100L, 77L, "ORD-SETTLE-1", null));

        verify(notificationService, never()).create(any());
    }

    @Test
    void swallowsNotificationFailure() {
        when(notificationService.create(any(Notification.class))).thenThrow(new RuntimeException("db down"));

        assertDoesNotThrow(() -> notifier().onOrderSettled(
                new OrderSettledEvent(100L, 77L, "ORD-SETTLE-1", new BigDecimal("10.00"))));
    }
}
