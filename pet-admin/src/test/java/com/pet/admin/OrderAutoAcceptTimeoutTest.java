package com.pet.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.boarding.service.BusinessHoursService;
import com.pet.boarding.service.BusinessHoursTargetResolver;
import com.pet.boarding.service.KeeperAttendanceService;
import com.pet.boarding.service.KeeperService;
import com.pet.boarding.service.MerchantService;
import com.pet.common.BusinessException;
import com.pet.common.OrderStatus;
import com.pet.common.StatusCode;
import com.pet.finance.service.AccountingService;
import com.pet.finance.service.WalletService;
import com.pet.marketing.service.CouponService;
import com.pet.system.service.UserService;
import com.pet.mq.MessageSender;
import com.pet.order.controller.OrderController;
import com.pet.order.entity.Payment;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.mapper.PaymentMapper;
import com.pet.order.mq.OrderAcceptTimeoutListener;
import com.pet.order.service.OrderService;
import com.pet.order.service.OrderSnapshotService;
import com.pet.order.service.OrderStatusBroadcaster;
import com.pet.order.service.impl.OrderServiceImpl;
import com.pet.order.service.impl.PaymentServiceImpl;
import com.pet.pet.mapper.PetMapper;
import com.pet.security.JwtAuthenticationToken;
import com.pet.system.mapper.UserMapper;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OrderAutoAcceptTimeoutTest {

    @Mock private PaymentMapper paymentMapper;
    @Mock private com.pet.boarding.mapper.ServiceCategoryMapper serviceCategoryMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private KeeperService keeperService;
    @Mock private OrderStatusBroadcaster orderStatusBroadcaster;
    @Mock private AccountingService accountingService;
    @Mock private CouponService couponService;
    @Mock private UserService userService;
    @Mock private MessageSender messageSender;
    @Mock private PetMapper petMapper;
    @Mock private KeeperMapper keeperMapper;
    @Mock private MerchantMapper merchantMapper;
    @Mock private MerchantService merchantService;
    @Mock private ServiceItemMapper serviceItemMapper;
    @Mock private UserMapper userMapper;
    @Mock private OrderSnapshotService orderSnapshotService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private KeeperAttendanceService keeperAttendanceService;
    @Mock private OrderService orderService;
    @Mock private WalletService walletService;
    @Mock private BusinessHoursService businessHoursService;
    @Mock private BusinessHoursTargetResolver businessHoursTargetResolver;
    @Mock private Channel channel;

    @Test
    void paySchedulesAcceptTimeoutAfterOrderBecomesPaid() {
        Payment payment = payment("PAY001", 10L, 100L, BigDecimal.ZERO);
        PetOrder order = order(100L, "ORD001", OrderStatus.PENDING);
        order.setOwner_id_wsh(7L);
        order.setFinal_amount_wsh(payment.getAmount_wsh());
        order.setCreated_at_wsh(LocalDateTime.now());

        when(paymentMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(payment);
        when(orderMapper.selectById(100L)).thenReturn(order);
        when(paymentMapper.update(any(Payment.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);

        PaymentServiceImpl paymentService = new PaymentServiceImpl(
                paymentMapper, orderMapper, orderStatusBroadcaster, accountingService, couponService,
                userService, messageSender, orderService, eventPublisher);

        paymentService.pay(7L, "PAY001", "123456");

        verify(couponService).markUsedForOrder(100L, "ORD001");
        verify(orderStatusBroadcaster).broadcast(order);
        verify(messageSender).sendOrderAcceptTimeout("ORD001");
        // 支付成功后立即触发系统自动派单
        verify(orderService).autoAssignPaidOrder("ORD001");
    }

    @Test
    void createPaymentCancelsExpiredPendingOrderBeforeCreatingPayment() {
        PetOrder order = order(101L, "ORD_EXPIRED_CREATE", OrderStatus.PENDING);
        order.setOwner_id_wsh(7L);
        order.setCreated_at_wsh(LocalDateTime.now().minusMinutes(16));
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);

        PaymentServiceImpl paymentService = new PaymentServiceImpl(
                paymentMapper, orderMapper, orderStatusBroadcaster, accountingService, couponService,
                userService, messageSender, orderService, eventPublisher);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paymentService.createPayment(7L, "ORD_EXPIRED_CREATE", "balance"));

        assertEquals(400, exception.getCode());
        verify(orderService).cancelPendingOrderIfPaymentTimeout("ORD_EXPIRED_CREATE");
        verify(paymentMapper, never()).insert(any(Payment.class));
    }

    @Test
    void payCancelsExpiredPendingOrderBeforeMarkingPaymentSuccess() {
        Payment payment = payment("PAY_EXPIRED", 11L, 102L, BigDecimal.ZERO);
        payment.setOrder_no_wsh("ORD_EXPIRED_PAY");
        PetOrder order = order(102L, "ORD_EXPIRED_PAY", OrderStatus.PENDING);
        order.setOwner_id_wsh(7L);
        order.setCreated_at_wsh(LocalDateTime.now().minusMinutes(16));
        when(paymentMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(payment);
        when(orderMapper.selectById(102L)).thenReturn(order);

        PaymentServiceImpl paymentService = new PaymentServiceImpl(
                paymentMapper, orderMapper, orderStatusBroadcaster, accountingService, couponService,
                userService, messageSender, orderService, eventPublisher);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paymentService.pay(7L, "PAY_EXPIRED", "123456"));

        assertEquals(400, exception.getCode());
        verify(orderService).cancelPendingOrderIfPaymentTimeout("ORD_EXPIRED_PAY");
        verify(paymentMapper, never()).update(any(Payment.class), any(LambdaUpdateWrapper.class));
        verify(orderMapper, never()).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
    }

    @Test
    void autoAcceptTimeoutAutoAssignsStillPaidOrders() {
        PetOrder order = order(100L, "ORD002", OrderStatus.PAID);
        order.setMerchant_id_wsh(10L);
        stubAvailableKeeper();

        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);

        OrderServiceImpl orderServiceImpl = orderService();

        assertTrue(orderServiceImpl.autoAcceptPaidOrderIfTimeout("ORD002"));
        assertEquals(OrderStatus.CONFIRMED, order.getStatus_wsh());
        assertEquals(20L, order.getKeeper_id_wsh());
        verify(orderStatusBroadcaster).broadcast(order);
    }

    @Test
    void autoAcceptTimeoutIgnoresOrdersThatAreNoLongerPaid() {
        PetOrder order = order(100L, "ORD003", OrderStatus.CANCELLED);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);

        OrderServiceImpl orderServiceImpl = orderService();

        assertFalse(orderServiceImpl.autoAcceptPaidOrderIfTimeout("ORD003"));
        verify(orderMapper, never()).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
        verify(orderStatusBroadcaster, never()).broadcast(any());
    }

    @Test
    void fallbackScannerAutoAcceptsTimedOutPaidOrders() {
        PetOrder order = order(103L, "ORD_TIMEOUT", OrderStatus.PAID);
        order.setMerchant_id_wsh(10L);
        stubAvailableKeeper();

        // 兜底扫描直接查订单表（status=paid 且 updated_at 早于阈值），不再从支付记录反查
        when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(order), List.of());
        // 批量扫描逐单委托给单笔方法（各自独立事务），单笔方法按订单号重新查一次
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);

        int accepted = orderService().autoAcceptPaidOrdersIfTimeout();

        assertEquals(1, accepted);
        assertEquals(OrderStatus.CONFIRMED, order.getStatus_wsh());
        verify(orderStatusBroadcaster).broadcast(order);
    }

    @Test
    void acceptTimeoutListenerAcksHandledMessage() throws Exception {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(42L);
        Message message = new Message("ORD004".getBytes(), properties);
        when(orderService.autoAcceptPaidOrderIfTimeout("ORD004")).thenReturn(true);

        new OrderAcceptTimeoutListener(orderService).handleAcceptTimeout("ORD004", message, channel);

        verify(orderService).autoAcceptPaidOrderIfTimeout("ORD004");
        verify(channel).basicAck(42L, false);
        verify(channel, never()).basicNack(eq(42L), eq(false), eq(false));
    }

    @Test
    void acceptTimeoutListenerNacksFailedMessage() throws Exception {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(43L);
        Message message = new Message("ORD005".getBytes(), properties);
        when(orderService.autoAcceptPaidOrderIfTimeout("ORD005")).thenThrow(new RuntimeException("boom"));

        new OrderAcceptTimeoutListener(orderService).handleAcceptTimeout("ORD005", message, channel);

        verify(channel).basicNack(43L, false, false);
        verify(channel, never()).basicAck(eq(43L), eq(false));
    }

    @Test
    void autoAcceptUsesConditionalPaidToConfirmedUpdate() {
        PetOrder order = order(100L, "ORD006", OrderStatus.PAID);
        order.setMerchant_id_wsh(10L);
        stubAvailableKeeper();

        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);

        orderService().autoAcceptPaidOrderIfTimeout("ORD006");

        ArgumentCaptor<PetOrder> updateCaptor = ArgumentCaptor.forClass(PetOrder.class);
        verify(orderMapper).update(updateCaptor.capture(), any(LambdaUpdateWrapper.class));
        assertEquals(OrderStatus.CONFIRMED, updateCaptor.getValue().getStatus_wsh());
    }

    @Test
    void cancellationRequiresOrderId() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(
                new OrderController(orderService, keeperMapper, merchantService, null, null)).build();
        var owner = new JwtAuthenticationToken(7L, "owner", List.of());
        mvc.perform(post("/api/orders/cancel").principal(owner).contentType("application/json")
                        .content("{\"order_no_wsh\":\"ORD001\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(orderService);
        mvc.perform(post("/api/orders/cancel").principal(owner).contentType("application/json")
                        .content("{\"order_id_wsh\":1}"))
                .andExpect(status().isOk());
        verify(orderService).cancelOrder(7L, 1L);
    }

    @Test
    void onlyOwnerCanCancelPendingOrderOnce() {
        PetOrder pending = order(1L, "ORD001", OrderStatus.PENDING);
        pending.setOwner_id_wsh(7L);
        when(orderMapper.selectById(1L)).thenReturn(pending);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(0, 1);
        OrderService service = orderService();
        assertThrows(BusinessException.class, () -> service.cancelOrder(8L, 1L));
        verify(orderMapper, never()).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
        assertThrows(BusinessException.class, () -> service.cancelOrder(7L, 1L));
        verifyNoInteractions(couponService);

        service.cancelOrder(7L, 1L);
        assertEquals(OrderStatus.CANCELLED, pending.getStatus_wsh());
        assertThrows(BusinessException.class, () -> service.cancelOrder(7L, 1L));
        verify(couponService).releaseForOrder(1L);
    }

    private OrderServiceImpl orderService() {
        return new OrderServiceImpl(
                orderMapper,
                petMapper,
                keeperMapper,
                merchantMapper,
                merchantService,
                serviceItemMapper,
                userMapper,
                orderSnapshotService,
                eventPublisher,
                orderStatusBroadcaster,
                messageSender,
                accountingService,
                keeperAttendanceService,
                couponService,
                businessHoursService,
                businessHoursTargetResolver,
                serviceCategoryMapper, keeperService);
    }

    private Payment payment(String payNo, Long id, Long orderId, BigDecimal amount) {
        Payment payment = new Payment();
        payment.setId_wsh(id);
        payment.setOrder_id_wsh(orderId);
        payment.setOrder_no_wsh("ORD001");
        payment.setPay_no_wsh(payNo);
        payment.setPurpose_wsh("order");
        payment.setAmount_wsh(amount);
        payment.setMethod_wsh("balance");
        payment.setStatus_wsh("pending");
        return payment;
    }

    private PetOrder order(Long id, String orderNo, String status) {
        PetOrder order = new PetOrder();
        order.setId_wsh(id);
        order.setOrder_no_wsh(orderNo);
        order.setStatus_wsh(status);
        order.setStart_date_wsh(LocalDate.now().plusDays(1));
        order.setEnd_date_wsh(LocalDate.now().plusDays(3));
        return order;
    }

    private void stubAvailableKeeper() {
        Keeper keeper = new Keeper();
        keeper.setId_wsh(20L);
        keeper.setUser_id_wsh(2L);
        keeper.setMerchant_id_wsh(10L);
        keeper.setStatus_wsh(StatusCode.KEEPER_ACTIVE.getValue());
        keeper.setMax_pets_wsh(3);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(keeper));
        when(keeperMapper.selectMaxPetsForUpdate(20L)).thenReturn(keeper.getMax_pets_wsh());

        Merchant merchant = new Merchant();
        merchant.setId_wsh(10L);
        merchant.setStatus_wsh(StatusCode.MERCHANT_APPROVED.getValue());
        merchant.setFuture_booking_enabled_wsh(1);
        when(merchantMapper.selectById(10L)).thenReturn(merchant);
    }
}
