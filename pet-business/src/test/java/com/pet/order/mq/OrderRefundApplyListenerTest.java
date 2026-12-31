package com.pet.order.mq;

import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.RefundStatus;
import com.pet.customer.mapper.MqConsumeLogMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.operation.service.RoleRecipientResolver;
import com.pet.order.entity.PetOrder;
import com.pet.order.entity.Refund;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.mapper.RefundMapper;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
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

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderRefundApplyListenerTest {

    @Mock private RefundMapper refundMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private MerchantMapper merchantMapper;
    @Mock private UserMapper userMapper;
    @Mock private NotificationService notificationService;
    @Mock private MqConsumeLogMapper consumeLogMapper;
    @Mock private RoleRecipientResolver roleRecipientResolver;
    @Mock private Channel channel;

    private OrderRefundApplyListener listener;

    @BeforeEach
    void setUp() {
        listener = new OrderRefundApplyListener(refundMapper, orderMapper, merchantMapper, userMapper,
                notificationService, consumeLogMapper, roleRecipientResolver);
    }

    private Message message() {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(1L);
        return new Message("88".getBytes(), props);
    }

    private Refund refund(String status) {
        Refund refund = new Refund();
        refund.setId_wsh(88L);
        refund.setOrder_id_wsh(20L);
        refund.setOrder_no_wsh("ORD-REFUND-1");
        refund.setAmount_wsh(new BigDecimal("80.00"));
        refund.setReason_wsh("临时有事");
        refund.setStatus_wsh(status);
        return refund;
    }

    private PetOrder order() {
        PetOrder order = new PetOrder();
        order.setId_wsh(20L);
        order.setOrder_no_wsh("ORD-REFUND-1");
        order.setOwner_id_wsh(10L);
        order.setMerchant_id_wsh(30L);
        return order;
    }

    private Merchant merchant() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(30L);
        merchant.setUser_id_wsh(40L);
        return merchant;
    }

    private User owner() {
        User user = new User();
        user.setId_wsh(10L);
        user.setNickname_wsh("小明");
        return user;
    }

    @Test
    void pendingRefundNotifiesAllAdminsAndMerchant() throws Exception {
        when(refundMapper.selectById(88L)).thenReturn(refund(RefundStatus.PENDING));
        when(orderMapper.selectById(20L)).thenReturn(order());
        when(userMapper.selectById(10L)).thenReturn(owner());
        when(merchantMapper.selectById(30L)).thenReturn(merchant());
        when(roleRecipientResolver.findActiveUserIdsByRole("ADMIN")).thenReturn(List.of(1L, 2L));
        when(consumeLogMapper.insertClaim(anyString(), anyString())).thenReturn(1);

        listener.handleOrderRefundApply("88", message(), channel);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(3)).create(captor.capture());
        List<Notification> sent = captor.getAllValues();

        Notification admin1 = sent.get(0);
        assertEquals(1L, admin1.getUser_id_wsh());
        assertEquals("新的退款申请待审核", admin1.getTitle_wsh());
        assertTrue(admin1.getContent_wsh().contains("小明"));
        assertTrue(admin1.getContent_wsh().contains("ORD-REFUND-1"));
        assertTrue(admin1.getContent_wsh().contains("80.00"));
        assertTrue(admin1.getContent_wsh().contains("临时有事"));
        assertEquals("refund_admin", admin1.getType_wsh());
        assertEquals(88L, admin1.getRelated_id_wsh());

        Notification admin2 = sent.get(1);
        assertEquals(2L, admin2.getUser_id_wsh());
        assertEquals("新的退款申请待审核", admin2.getTitle_wsh());
        assertEquals("refund_admin", admin2.getType_wsh());

        Notification merchantNotification = sent.get(2);
        assertEquals(40L, merchantNotification.getUser_id_wsh());
        assertEquals("用户发起退款申请", merchantNotification.getTitle_wsh());
        assertEquals("refund", merchantNotification.getType_wsh());
        assertEquals(88L, merchantNotification.getRelated_id_wsh());

        verify(consumeLogMapper).insertClaim("order-refund-apply", "88:admin-apply:1");
        verify(consumeLogMapper).insertClaim("order-refund-apply", "88:admin-apply:2");
        verify(consumeLogMapper).insertClaim("order-refund-apply", "88:merchant-apply");
        verify(channel).basicAck(1L, false);
    }

    @Test
    void autoRefundNotifiesMerchantButNotAdmins() throws Exception {
        when(refundMapper.selectById(88L)).thenReturn(refund(RefundStatus.COMPLETED));
        when(orderMapper.selectById(20L)).thenReturn(order());
        when(userMapper.selectById(10L)).thenReturn(owner());
        when(merchantMapper.selectById(30L)).thenReturn(merchant());
        when(consumeLogMapper.insertClaim(anyString(), anyString())).thenReturn(1);

        listener.handleOrderRefundApply("88", message(), channel);

        verify(roleRecipientResolver, never()).findActiveUserIdsByRole(anyString());
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(1)).create(captor.capture());
        assertEquals(40L, captor.getValue().getUser_id_wsh());
        assertEquals("订单已自动退款", captor.getValue().getTitle_wsh());
        assertEquals("refund", captor.getValue().getType_wsh());
        verify(consumeLogMapper, never()).insertClaim("order-refund-apply", "88:admin-apply:1");
        verify(channel).basicAck(1L, false);
    }

    @Test
    void skipsAlreadyNotifiedAdminAndStillNotifiesOthers() throws Exception {
        when(refundMapper.selectById(88L)).thenReturn(refund(RefundStatus.PENDING));
        when(orderMapper.selectById(20L)).thenReturn(order());
        when(userMapper.selectById(10L)).thenReturn(owner());
        when(merchantMapper.selectById(30L)).thenReturn(merchant());
        when(roleRecipientResolver.findActiveUserIdsByRole("ADMIN")).thenReturn(List.of(1L, 2L));
        when(consumeLogMapper.insertClaim("order-refund-apply", "88:admin-apply:1"))
                .thenThrow(new DuplicateKeyException("duplicate"));
        when(consumeLogMapper.insertClaim("order-refund-apply", "88:admin-apply:2")).thenReturn(1);
        when(consumeLogMapper.insertClaim("order-refund-apply", "88:merchant-apply")).thenReturn(1);

        listener.handleOrderRefundApply("88", message(), channel);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(2)).create(captor.capture());
        assertEquals(List.of(2L, 40L),
                captor.getAllValues().stream().map(Notification::getUser_id_wsh).toList());
        verify(channel).basicAck(1L, false);
    }

    @Test
    void releasesClaimAndNacksWhenAdminNotificationFails() throws Exception {
        when(refundMapper.selectById(88L)).thenReturn(refund(RefundStatus.PENDING));
        when(orderMapper.selectById(20L)).thenReturn(order());
        when(userMapper.selectById(10L)).thenReturn(owner());
        when(roleRecipientResolver.findActiveUserIdsByRole("ADMIN")).thenReturn(List.of(1L));
        when(consumeLogMapper.insertClaim("order-refund-apply", "88:admin-apply:1")).thenReturn(1);
        when(notificationService.create(any(Notification.class))).thenThrow(new RuntimeException("db down"));

        listener.handleOrderRefundApply("88", message(), channel);

        verify(consumeLogMapper).releaseClaim("order-refund-apply", "88:admin-apply:1");
        verify(channel).basicNack(1L, false, false);
    }

    @Test
    void notifiesAdminsEvenWhenMerchantIsMissing() throws Exception {
        PetOrder orderWithoutMerchant = order();
        orderWithoutMerchant.setMerchant_id_wsh(null);
        when(refundMapper.selectById(88L)).thenReturn(refund(RefundStatus.PENDING));
        when(orderMapper.selectById(20L)).thenReturn(orderWithoutMerchant);
        when(userMapper.selectById(10L)).thenReturn(owner());
        when(roleRecipientResolver.findActiveUserIdsByRole("ADMIN")).thenReturn(List.of(1L));
        when(consumeLogMapper.insertClaim("order-refund-apply", "88:admin-apply:1")).thenReturn(1);

        listener.handleOrderRefundApply("88", message(), channel);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(1)).create(captor.capture());
        assertEquals(1L, captor.getValue().getUser_id_wsh());
        assertEquals("refund_admin", captor.getValue().getType_wsh());
        verify(channel).basicAck(1L, false);
    }
}
