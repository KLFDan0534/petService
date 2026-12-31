package com.pet.order.mq;

import com.pet.common.OrderStatus;
import com.pet.customer.mapper.MqConsumeLogMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderRefundNotifyListenerTest {

    @Mock private OrderMapper orderMapper;
    @Mock private NotificationService notificationService;
    @Mock private MqConsumeLogMapper consumeLogMapper;
    @Mock private Channel channel;

    private OrderRefundNotifyListener listener;

    @BeforeEach
    void setUp() {
        listener = new OrderRefundNotifyListener(orderMapper, notificationService, consumeLogMapper);
    }

    private Message message() {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(1L);
        return new Message("1575".getBytes(), props);
    }

    private PetOrder cancelledOrder() {
        PetOrder order = new PetOrder();
        order.setId_wsh(1575L);
        order.setOrder_no_wsh("ORD202612299DD67E8C");
        order.setOwner_id_wsh(78L);
        order.setStatus_wsh(OrderStatus.CANCELLED);
        return order;
    }

    @Test
    void createsNotificationForOrderOwnerAndAcks() throws Exception {
        when(orderMapper.selectById(1575L)).thenReturn(cancelledOrder());
        when(consumeLogMapper.insertClaim("order-refund-notify", "1575:direct-refund")).thenReturn(1);

        listener.handleOrderRefundNotify("1575", message(), channel);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        Notification n = captor.getValue();
        assertEquals(78L, n.getUser_id_wsh());
        assertEquals("退款完成通知", n.getTitle_wsh());
        assertEquals("您的订单「ORD202612299DD67E8C」退款已完成，请登录网站查看详细信息。", n.getContent_wsh());
        assertEquals("refund_result", n.getType_wsh());
        assertEquals(1575L, n.getRelated_id_wsh());
        assertEquals(0, n.getIs_read_wsh());
        verify(channel).basicAck(1L, false);
    }

    @Test
    void skipsDuplicateEventAndAcks() throws Exception {
        when(orderMapper.selectById(1575L)).thenReturn(cancelledOrder());
        when(consumeLogMapper.insertClaim("order-refund-notify", "1575:direct-refund"))
                .thenThrow(new DuplicateKeyException("duplicate"));

        listener.handleOrderRefundNotify("1575", message(), channel);

        verify(notificationService, never()).create(any());
        verify(channel).basicAck(1L, false);
    }

    @Test
    void skipsWhenOrderNotCancelled() throws Exception {
        PetOrder order = cancelledOrder();
        order.setStatus_wsh(OrderStatus.CONFIRMED);
        when(orderMapper.selectById(1575L)).thenReturn(order);

        listener.handleOrderRefundNotify("1575", message(), channel);

        verify(notificationService, never()).create(any());
        verify(consumeLogMapper, never()).insertClaim(any(), any());
        verify(channel).basicAck(1L, false);
    }

    @Test
    void releasesClaimAndNacksWhenNotificationFails() throws Exception {
        when(orderMapper.selectById(1575L)).thenReturn(cancelledOrder());
        when(consumeLogMapper.insertClaim("order-refund-notify", "1575:direct-refund")).thenReturn(1);
        when(notificationService.create(any())).thenThrow(new RuntimeException("db down"));

        listener.handleOrderRefundNotify("1575", message(), channel);

        verify(consumeLogMapper).releaseClaim("order-refund-notify", "1575:direct-refund");
        verify(channel).basicNack(1L, false, false);
    }
}
