package com.pet.order.listener;

import com.pet.boarding.entity.Keeper;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.dto.OrderSnapshotDTO;
import com.pet.order.entity.PetOrder;
import com.pet.order.event.OrderReassignedEvent;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.service.OrderSnapshotService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderReassignedNotifierTest {

    @Mock private OrderMapper orderMapper;
    @Mock private KeeperMapper keeperMapper;
    @Mock private ServiceItemMapper serviceItemMapper;
    @Mock private OrderSnapshotService orderSnapshotService;
    @Mock private NotificationService notificationService;

    private OrderReassignedNotifier notifier() {
        return new OrderReassignedNotifier(orderMapper, keeperMapper, serviceItemMapper,
                orderSnapshotService, notificationService);
    }

    private PetOrder order() {
        PetOrder order = new PetOrder();
        order.setId_wsh(100L);
        order.setOrder_no_wsh("ORD-REASSIGN");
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
    void notifiesOwnerNewKeeperAndPreviousKeeper() {
        when(orderMapper.selectById(100L)).thenReturn(order());
        when(serviceItemMapper.selectById(40L)).thenReturn(service(40L, "猫咪寄养"));
        when(keeperMapper.selectById(21L)).thenReturn(keeper(21L, 31L, "新照护师"));
        when(keeperMapper.selectById(20L)).thenReturn(keeper(20L, 30L, "原照护师"));

        notifier().onOrderReassigned(new OrderReassignedEvent(100L, 20L, 21L, 5L));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(3)).create(captor.capture());
        List<Notification> sent = captor.getAllValues();

        Notification owner = sent.get(0);
        assertEquals(7L, owner.getUser_id_wsh());
        assertEquals(31L, owner.getSender_id_wsh());
        assertEquals("订单已改派", owner.getTitle_wsh());
        assertTrue(owner.getContent_wsh().contains("猫咪寄养"));
        assertTrue(owner.getContent_wsh().contains("新照护师"));
        assertFalse(owner.getContent_wsh().contains("ORD-REASSIGN"));
        assertEquals("order", owner.getType_wsh());
        assertEquals(100L, owner.getRelated_id_wsh());

        Notification newKeeper = sent.get(1);
        assertEquals(31L, newKeeper.getUser_id_wsh());
        assertEquals(5L, newKeeper.getSender_id_wsh());
        assertEquals("订单已改派给您", newKeeper.getTitle_wsh());
        assertTrue(newKeeper.getContent_wsh().contains("猫咪寄养"));
        assertFalse(newKeeper.getContent_wsh().contains("ORD-REASSIGN"));
        assertEquals("order", newKeeper.getType_wsh());
        assertEquals(100L, newKeeper.getRelated_id_wsh());

        Notification previousKeeper = sent.get(2);
        assertEquals(30L, previousKeeper.getUser_id_wsh());
        assertEquals(5L, previousKeeper.getSender_id_wsh());
        assertEquals("订单已改派", previousKeeper.getTitle_wsh());
        assertTrue(previousKeeper.getContent_wsh().contains("猫咪寄养"));
        assertFalse(previousKeeper.getContent_wsh().contains("ORD-REASSIGN"));
        assertEquals("order", previousKeeper.getType_wsh());
        assertEquals(100L, previousKeeper.getRelated_id_wsh());
    }

    @Test
    void notifiesOwnerAgainOnEachReassignmentWithoutOrderNo() {
        when(orderMapper.selectById(100L)).thenReturn(order());
        when(serviceItemMapper.selectById(40L)).thenReturn(service(40L, "狗狗日托"));
        when(keeperMapper.selectById(22L)).thenReturn(keeper(22L, 32L, "第三照护师"));
        when(keeperMapper.selectById(20L)).thenReturn(keeper(20L, 30L, "原照护师"));
        when(keeperMapper.selectById(21L)).thenReturn(keeper(21L, 31L, "新照护师"));

        notifier().onOrderReassigned(new OrderReassignedEvent(100L, 20L, 21L, 5L));
        notifier().onOrderReassigned(new OrderReassignedEvent(100L, 21L, 22L, 5L));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(6)).create(captor.capture());
        List<Notification> ownerNotifications = captor.getAllValues().stream()
                .filter(n -> n.getUser_id_wsh() != null && n.getUser_id_wsh().equals(7L))
                .toList();
        assertEquals(2, ownerNotifications.size());
        assertTrue(ownerNotifications.get(0).getContent_wsh().contains("新照护师"));
        assertTrue(ownerNotifications.get(1).getContent_wsh().contains("第三照护师"));
        ownerNotifications.forEach(n -> {
            assertTrue(n.getContent_wsh().contains("狗狗日托"));
            assertFalse(n.getContent_wsh().contains("ORD-REASSIGN"));
        });
    }

    @Test
    void fallsBackToOrderSnapshotServiceName() {
        when(orderMapper.selectById(100L)).thenReturn(order());
        when(serviceItemMapper.selectById(40L)).thenReturn(null);
        OrderSnapshotDTO snapshot = new OrderSnapshotDTO();
        snapshot.setService_snapshot_wsh(Map.of("name_wsh", "快照服务名"));
        when(orderSnapshotService.findDTOMapByOrderIds(Set.of(100L))).thenReturn(Map.of(100L, snapshot));
        when(keeperMapper.selectById(21L)).thenReturn(null);

        notifier().onOrderReassigned(new OrderReassignedEvent(100L, 20L, 21L, 5L));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(1)).create(captor.capture());
        assertTrue(captor.getValue().getContent_wsh().contains("快照服务名"));
        assertFalse(captor.getValue().getContent_wsh().contains("ORD-REASSIGN"));
    }

    @Test
    void skipsMissingOrder() {
        when(orderMapper.selectById(100L)).thenReturn(null);

        notifier().onOrderReassigned(new OrderReassignedEvent(100L, 20L, 21L, 5L));

        verify(notificationService, times(0)).create(any());
        verifyNoInteractions(serviceItemMapper, orderSnapshotService);
    }

    @Test
    void swallowsNotificationFailure() {
        when(orderMapper.selectById(100L)).thenReturn(order());
        when(serviceItemMapper.selectById(40L)).thenReturn(service(40L, "猫咪寄养"));
        when(keeperMapper.selectById(21L)).thenReturn(keeper(21L, 31L, "新照护师"));
        when(notificationService.create(any())).thenThrow(new RuntimeException("db down"));

        notifier().onOrderReassigned(new OrderReassignedEvent(100L, 20L, 21L, 5L));

        verify(notificationService, times(1)).create(any());
    }
}
