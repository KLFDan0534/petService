package com.pet.fulfillment.mq;

import com.pet.boarding.entity.Keeper;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.pet.entity.CareRecord;
import com.pet.pet.mapper.CareRecordMapper;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CareRecordNotificationListenerTest {

    @Mock private CareRecordMapper careRecordMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private KeeperMapper keeperMapper;
    @Mock private NotificationService notificationService;
    @Mock private Channel channel;

    private CareRecordNotificationListener listener;

    @BeforeEach
    void setUp() {
        listener = new CareRecordNotificationListener(careRecordMapper, orderMapper, keeperMapper, notificationService);
    }

    private Message message() {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(1L);
        return new Message("1".getBytes(), props);
    }

    @Test
    void createsNotificationForOrderOwnerAndAcks() throws Exception {
        CareRecord record = new CareRecord();
        record.setId_wsh(1L);
        record.setOrder_id_wsh(7L);
        record.setKeeper_id_wsh(2L);
        record.setType_wsh("feed");
        record.setContent_wsh("已喂食");
        PetOrder order = new PetOrder();
        order.setId_wsh(7L);
        order.setOwner_id_wsh(10L);
        Keeper keeper = new Keeper();
        keeper.setUser_id_wsh(5L);
        when(careRecordMapper.selectById(1L)).thenReturn(record);
        when(orderMapper.selectById(7L)).thenReturn(order);
        when(keeperMapper.selectById(2L)).thenReturn(keeper);

        listener.handleCareRecordNotification("1", message(), channel);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        Notification n = captor.getValue();
        assertEquals(10L, n.getUser_id_wsh());
        assertEquals(5L, n.getSender_id_wsh());
        assertEquals("照护动态更新", n.getTitle_wsh());
        assertEquals("[喂食] 已喂食", n.getContent_wsh());
        assertEquals("care_record", n.getType_wsh());
        assertEquals(7L, n.getRelated_id_wsh());
        verify(channel).basicAck(1L, false);
    }

    @Test
    void skipsWhenRecordMissing() throws Exception {
        when(careRecordMapper.selectById(1L)).thenReturn(null);

        listener.handleCareRecordNotification("1", message(), channel);

        verify(notificationService, never()).create(any());
        verify(channel).basicAck(1L, false);
    }

    @Test
    void nacksWithoutRequeueWhenProcessingFails() throws Exception {
        when(careRecordMapper.selectById(1L)).thenThrow(new RuntimeException("db down"));

        listener.handleCareRecordNotification("1", message(), channel);

        verify(notificationService, never()).create(any());
        verify(channel).basicNack(1L, false, false);
    }
}
