package com.pet.order.listener;

import com.pet.boarding.entity.Keeper;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.dto.OrderSnapshotDTO;
import com.pet.order.entity.PetOrder;
import com.pet.order.event.OrderAcceptedEvent;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.service.OrderSnapshotService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderAcceptedNotifierTest {

    @Mock private OrderMapper orderMapper;
    @Mock private KeeperMapper keeperMapper;
    @Mock private ServiceItemMapper serviceItemMapper;
    @Mock private OrderSnapshotService orderSnapshotService;
    @Mock private NotificationService notificationService;

    private OrderAcceptedNotifier notifier() {
        return new OrderAcceptedNotifier(orderMapper, keeperMapper, serviceItemMapper,
                orderSnapshotService, notificationService);
    }

    private PetOrder order() {
        PetOrder order = new PetOrder();
        order.setId_wsh(100L);
        order.setOrder_no_wsh("ORD-ACCEPT-1");
        order.setOwner_id_wsh(7L);
        order.setService_id_wsh(40L);
        return order;
    }

    private ServiceItem service(Long id, String name) {
        ServiceItem service = new ServiceItem();
        service.setId_wsh(id);
        service.setName_wsh(name);
        return service;
    }

    private Keeper keeper(Long id, Long userId, String name) {
        Keeper keeper = new Keeper();
        keeper.setId_wsh(id);
        keeper.setUser_id_wsh(userId);
        keeper.setName_wsh(name);
        return keeper;
    }

    @Test
    void notifiesBothOwnerAndKeeperWhenAutoAssigned() {
        when(orderMapper.selectById(100L)).thenReturn(order());
        when(serviceItemMapper.selectById(40L)).thenReturn(service(40L, "猫咪寄养"));
        when(keeperMapper.selectById(21L)).thenReturn(keeper(21L, 31L, "张姐"));

        notifier().onOrderAccepted(new OrderAcceptedEvent(100L, 21L));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(2)).create(captor.capture());
        List<Notification> sent = captor.getAllValues();

        Notification owner = sent.get(0);
        assertEquals(7L, owner.getUser_id_wsh());
        assertEquals(31L, owner.getSender_id_wsh());
        assertEquals("订单已接单", owner.getTitle_wsh());
        assertTrue(owner.getContent_wsh().contains("猫咪寄养"));
        assertFalse(owner.getContent_wsh().contains("ORD-ACCEPT-1"));
        assertTrue(owner.getContent_wsh().contains("张姐"));
        assertEquals("order", owner.getType_wsh());
        assertEquals(100L, owner.getRelated_id_wsh());

        Notification keeperNotification = sent.get(1);
        assertEquals(31L, keeperNotification.getUser_id_wsh());
        assertEquals("新订单已分配", keeperNotification.getTitle_wsh());
        assertTrue(keeperNotification.getContent_wsh().contains("猫咪寄养"));
        assertFalse(keeperNotification.getContent_wsh().contains("ORD-ACCEPT-1"));
        assertEquals("order", keeperNotification.getType_wsh());
        assertEquals(100L, keeperNotification.getRelated_id_wsh());
    }

    @Test
    void skipsKeeperNotificationWhenKeeperHasNoAccount() {
        when(orderMapper.selectById(100L)).thenReturn(order());
        when(serviceItemMapper.selectById(40L)).thenReturn(service(40L, "猫咪寄养"));
        when(keeperMapper.selectById(21L)).thenReturn(keeper(21L, null, "张姐"));

        notifier().onOrderAccepted(new OrderAcceptedEvent(100L, 21L));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(1)).create(captor.capture());
        assertEquals(7L, captor.getValue().getUser_id_wsh());
        assertEquals("订单已接单", captor.getValue().getTitle_wsh());
    }

    @Test
    void doesNotDuplicateWhenKeeperAccountIsOrderOwner() {
        when(orderMapper.selectById(100L)).thenReturn(order());
        when(serviceItemMapper.selectById(40L)).thenReturn(service(40L, "猫咪寄养"));
        when(keeperMapper.selectById(21L)).thenReturn(keeper(21L, 7L, "张姐"));

        notifier().onOrderAccepted(new OrderAcceptedEvent(100L, 21L));

        verify(notificationService, times(1)).create(any(Notification.class));
    }

    @Test
    void keeperStillNotifiedWhenOwnerNotificationFails() {
        when(orderMapper.selectById(100L)).thenReturn(order());
        when(serviceItemMapper.selectById(40L)).thenReturn(service(40L, "猫咪寄养"));
        when(keeperMapper.selectById(21L)).thenReturn(keeper(21L, 31L, "张姐"));
        List<Long> createdUserIds = new ArrayList<>();
        doAnswer(invocation -> {
            Notification notification = invocation.getArgument(0);
            if (Long.valueOf(7L).equals(notification.getUser_id_wsh())) {
                throw new RuntimeException("owner notify failed");
            }
            createdUserIds.add(notification.getUser_id_wsh());
            return notification;
        }).when(notificationService).create(any(Notification.class));

        assertDoesNotThrow(() -> notifier().onOrderAccepted(new OrderAcceptedEvent(100L, 21L)));

        assertEquals(List.of(31L), createdUserIds);
    }

    @Test
    void fallsBackToSnapshotServiceNameWhenServiceMissing() {
        when(orderMapper.selectById(100L)).thenReturn(order());
        when(serviceItemMapper.selectById(40L)).thenReturn(null);
        OrderSnapshotDTO snapshot = new OrderSnapshotDTO();
        snapshot.setService_snapshot_wsh(Map.of("name_wsh", "快照服务名"));
        when(orderSnapshotService.findDTOMapByOrderIds(Set.of(100L))).thenReturn(Map.of(100L, snapshot));
        when(keeperMapper.selectById(21L)).thenReturn(keeper(21L, 31L, "张姐"));

        notifier().onOrderAccepted(new OrderAcceptedEvent(100L, 21L));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(2)).create(captor.capture());
        captor.getAllValues().forEach(n -> {
            assertTrue(n.getContent_wsh().contains("快照服务名"));
            assertFalse(n.getContent_wsh().contains("ORD-ACCEPT-1"));
        });
    }
}
