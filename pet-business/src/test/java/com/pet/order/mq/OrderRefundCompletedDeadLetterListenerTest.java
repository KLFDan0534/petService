package com.pet.order.mq;

import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.operation.service.RoleRecipientResolver;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderRefundCompletedDeadLetterListenerTest {

    @Mock private RoleRecipientResolver roleRecipientResolver;
    @Mock private NotificationService notificationService;
    @Mock private Channel channel;

    private Message message() {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(2L);
        return new Message("88".getBytes(), props);
    }

    @Test
    void notifiesAllCustomerServiceUsersAndAcks() throws Exception {
        when(roleRecipientResolver.findActiveUserIdsByRole("CUSTOMER_SERVICE")).thenReturn(List.of(5L, 6L));
        OrderRefundCompletedDeadLetterListener listener =
                new OrderRefundCompletedDeadLetterListener(roleRecipientResolver, notificationService);

        listener.handleRefundCompletedDead("88", message(), channel);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(2)).create(captor.capture());
        assertEquals(List.of(5L, 6L),
                captor.getAllValues().stream().map(Notification::getUser_id_wsh).toList());
        assertEquals("退款异常待处理", captor.getAllValues().get(0).getTitle_wsh());
        assertTrue(captor.getAllValues().get(0).getContent_wsh().contains("88"));
        assertEquals("system", captor.getAllValues().get(0).getType_wsh());
        assertEquals(88L, captor.getAllValues().get(0).getRelated_id_wsh());
        verify(channel).basicAck(2L, false);
    }

    @Test
    void skipsWhenNoCustomerServiceFound() throws Exception {
        when(roleRecipientResolver.findActiveUserIdsByRole("CUSTOMER_SERVICE")).thenReturn(List.of());
        OrderRefundCompletedDeadLetterListener listener =
                new OrderRefundCompletedDeadLetterListener(roleRecipientResolver, notificationService);

        listener.handleRefundCompletedDead("88", message(), channel);

        verify(notificationService, never()).create(org.mockito.ArgumentMatchers.any());
        verify(channel).basicAck(2L, false);
    }
}
