package com.pet.order.mq;

import com.pet.common.RefundStatus;
import com.pet.customer.mapper.MqConsumeLogMapper;
import com.pet.marketing.service.CouponService;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.entity.PetOrder;
import com.pet.order.entity.Refund;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.mapper.RefundMapper;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderRefundCompleteListenerTest {

    @Mock private RefundMapper refundMapper;
    @Mock private MqConsumeLogMapper consumeLogMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private NotificationService notificationService;
    @Mock private CouponService couponService;
    @Mock private Channel channel;

    private OrderRefundCompleteListener listener;

    @BeforeEach
    void setUp() {
        listener = new OrderRefundCompleteListener(refundMapper, consumeLogMapper, orderMapper,
                notificationService, couponService);
    }

    private Message message() {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(1L);
        return new Message("88".getBytes(), props);
    }

    @Test
    void createsRefundResultNotificationForOrderOwnerAndAcks() throws Exception {
        Refund refund = new Refund();
        refund.setId_wsh(88L);
        refund.setOrder_id_wsh(100L);
        refund.setStatus_wsh(RefundStatus.COMPLETED);
        refund.setAmount_wsh(new BigDecimal("12.30"));
        refund.setOrder_no_wsh("ORD-REFUND-1");
        refund.setReason_wsh("行程有变");
        PetOrder order = new PetOrder();
        order.setId_wsh(100L);
        order.setOwner_id_wsh(7L);
        when(refundMapper.selectById(88L)).thenReturn(refund);
        when(orderMapper.selectById(100L)).thenReturn(order);
        when(consumeLogMapper.insertClaim("refund-complete", "88:completed")).thenReturn(1);

        listener.handleOrderRefund("88", message(), channel);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        Notification n = captor.getValue();
        assertEquals(7L, n.getUser_id_wsh());
        assertEquals("退款完成通知", n.getTitle_wsh());
        assertEquals("refund_result", n.getType_wsh());
        assertEquals(88L, n.getRelated_id_wsh());
        assertTrue(n.getContent_wsh().contains("12.30"));
        assertTrue(n.getContent_wsh().contains("行程有变"));
        verify(channel).basicAck(1L, false);
    }
}
