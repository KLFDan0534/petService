package com.pet.order.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.boarding.service.BusinessHoursService;
import com.pet.boarding.service.BusinessHoursTargetResolver;
import com.pet.boarding.service.KeeperAttendanceService;
import com.pet.boarding.service.MerchantService;
import com.pet.common.BusinessException;
import com.pet.common.OrderStatus;
import com.pet.common.StatusCode;
import com.pet.customer.mapper.RatingMapper;
import com.pet.finance.service.AccountingService;
import com.pet.marketing.service.CouponService;
import com.pet.mq.MessageSender;
import com.pet.order.dto.OrderCheckoutDTO;
import com.pet.order.dto.OrderCompleteRequestDTO;
import com.pet.order.entity.Payment;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.mapper.PaymentMapper;
import com.pet.order.service.OrderSnapshotService;
import com.pet.order.service.OrderStatusBroadcaster;
import com.pet.pet.mapper.PetMapper;
import com.pet.qualification.service.QualificationService;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 验证接走码、看护者权限与在岗状态，重复确认只结算一次。 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderCheckoutTest {

    private static final Long OWNER_ID = 7L;
    private static final Long KEEPER_USER_ID = 30L;
    private static final Long KEEPER_ID = 20L;
    private static final Long MERCHANT_ID = 10L;
    private static final String ORDER_NO = "ORD-CHECKOUT-1";

    @Mock private OrderMapper orderMapper;
    @Mock private com.pet.boarding.mapper.ServiceCategoryMapper serviceCategoryMapper;
    @Mock private PaymentMapper paymentMapper;
    @Mock private PetMapper petMapper;
    @Mock private KeeperMapper keeperMapper;
    @Mock private MerchantMapper merchantMapper;
    @Mock private MerchantService merchantService;
    @Mock private ServiceItemMapper serviceItemMapper;
    @Mock private UserMapper userMapper;
    @Mock private OrderSnapshotService orderSnapshotService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private QualificationService qualificationService;
    @Mock private OrderStatusBroadcaster orderStatusBroadcaster;
    @Mock private MessageSender messageSender;
    @Mock private AccountingService accountingService;
    @Mock private KeeperAttendanceService keeperAttendanceService;
    @Mock private CouponService couponService;
    @Mock private BusinessHoursService businessHoursService;
    @Mock private RatingMapper ratingMapper;

    private final BusinessHoursTargetResolver resolver = new BusinessHoursTargetResolver();

    @BeforeAll
    static void initMybatisPlusTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, PetOrder.class);
        TableInfoHelper.initTableInfo(assistant, Keeper.class);
        TableInfoHelper.initTableInfo(assistant, Merchant.class);
        TableInfoHelper.initTableInfo(assistant, ServiceItem.class);
        TableInfoHelper.initTableInfo(assistant, Payment.class);
    }

    private OrderServiceImpl service() {
        return new OrderServiceImpl(
                orderMapper, petMapper, keeperMapper, merchantMapper,
                merchantService, serviceItemMapper, userMapper, orderSnapshotService,
                eventPublisher, qualificationService, orderStatusBroadcaster,
                messageSender, accountingService, keeperAttendanceService,
                couponService, businessHoursService, resolver, ratingMapper, serviceCategoryMapper);
    }

    private PetOrder inProgressNightOrder() {
        PetOrder order = new PetOrder();
        order.setId_wsh(100L);
        order.setOrder_no_wsh(ORDER_NO);
        order.setOwner_id_wsh(OWNER_ID);
        order.setPet_id_wsh(1L);
        order.setKeeper_id_wsh(KEEPER_ID);
        order.setMerchant_id_wsh(MERCHANT_ID);
        order.setBilling_unit_wsh("night");
        order.setQuantity_wsh(1);
        order.setUnit_price_wsh(new BigDecimal("150.00"));
        order.setStart_date_wsh(LocalDate.now().minusDays(2));
        order.setEnd_date_wsh(LocalDate.now().minusDays(1));
        order.setDelivery_time_wsh(LocalDate.now().minusDays(2).atTime(14, 0));
        order.setPickup_time_wsh(LocalDate.now().minusDays(1).atTime(14, 30));
        order.setTotal_amount_wsh(new BigDecimal("150.00"));
        order.setFinal_amount_wsh(new BigDecimal("150.00"));
        order.setHandover_code_wsh("1234");
        order.setPickup_code_wsh("0042");
        order.setStatus_wsh(OrderStatus.IN_PROGRESS);
        order.setCreated_at_wsh(LocalDateTime.now().minusDays(3));
        return order;
    }

    private void stubAccess(PetOrder order) {
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(orderMapper.selectByIdForUpdate(order.getId_wsh())).thenReturn(order);

        Keeper keeper = new Keeper();
        keeper.setId_wsh(KEEPER_ID);
        keeper.setUser_id_wsh(KEEPER_USER_ID);
        keeper.setMerchant_id_wsh(MERCHANT_ID);
        keeper.setStatus_wsh(StatusCode.KEEPER_ACTIVE.getValue());
        keeper.setMax_pets_wsh(3);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(keeper));
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(keeper);

        Merchant merchant = new Merchant();
        merchant.setId_wsh(MERCHANT_ID);
        merchant.setUser_id_wsh(99L);
        merchant.setStatus_wsh(StatusCode.MERCHANT_APPROVED.getValue());
        merchant.setStore_status_wsh(1);
        when(merchantMapper.selectById(MERCHANT_ID)).thenReturn(merchant);

        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
    }

    private OrderCompleteRequestDTO request(String code) {
        OrderCompleteRequestDTO dto = new OrderCompleteRequestDTO();
        dto.setOrder_no_wsh(ORDER_NO);
        dto.setPickup_code_wsh(code);
        return dto;
    }

    // ============ 接走码 ============

    @Test
    void wrongPickupCodeWritesNothing() {
        PetOrder order = inProgressNightOrder();
        stubAccess(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service().completeOrder(KEEPER_USER_ID, request("9999")));

        assertEquals(400, ex.getCode());
        verify(orderMapper, never()).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
        verify(paymentMapper, never()).insert(any(Payment.class));
    }

    @Test
    void handoverCodeCannotBeUsedToCheckout() {
        PetOrder order = inProgressNightOrder();
        stubAccess(order);

        // AE14：送达码 1234 不能确认接走
        assertThrows(BusinessException.class,
                () -> service().completeOrder(KEEPER_USER_ID, request("1234")));
        verify(orderMapper, never()).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
    }

    @Test
    void malformedPickupCodeRejected() {
        PetOrder order = inProgressNightOrder();
        stubAccess(order);

        assertThrows(BusinessException.class,
                () -> service().completeOrder(KEEPER_USER_ID, request("42")));
        assertThrows(BusinessException.class,
                () -> service().completeOrder(KEEPER_USER_ID, request("00a2")));
        verify(orderMapper, never()).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
    }

    @Test
    void keeperNotOnDutyRejected() {
        PetOrder order = inProgressNightOrder();
        stubAccess(order);
        org.mockito.Mockito.doThrow(new BusinessException(400, "不在岗"))
                .when(keeperAttendanceService)
                .requireKeeperOnDuty(eq(KEEPER_ID), eq(MERCHANT_ID));

        assertThrows(BusinessException.class,
                () -> service().completeOrder(KEEPER_USER_ID, request("0042")));
        verify(paymentMapper, never()).insert(any(Payment.class));
    }

    @Test
    void unrelatedUserRejected() {
        PetOrder order = inProgressNightOrder();
        stubAccess(order);
        // 该用户既不是本单 keeper 也不是商家
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(merchantMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service().completeOrder(888L, request("0042")));
        assertEquals(403, ex.getCode());
    }

    @Test
    void wrongStatusRejected() {
        PetOrder order = inProgressNightOrder();
        order.setStatus_wsh(OrderStatus.CONFIRMED);
        stubAccess(order);

        assertThrows(BusinessException.class,
                () -> service().completeOrder(KEEPER_USER_ID, request("0042")));
        verify(paymentMapper, never()).insert(any(Payment.class));
    }

    // ============ 0 费：直接完成 ============

    @Test
    void freeCheckoutCompletesAndSettlesImmediately() {
        PetOrder order = inProgressNightOrder();
        stubAccess(order);
        // 免费截止远在未来 → H=0

        OrderCheckoutDTO result = service().completeOrder(KEEPER_USER_ID, request("0042"));

        assertTrue(result.getCompleted_wsh());
        // 接走时不再发起支付
        verify(paymentMapper, never()).insert(any(Payment.class));
        // 结算一次
        verify(accountingService, times(1)).transfer(any(), any(), any(), any(), any(), any(), any(), any(), any());
    }
    @Test
    void fullyDiscountedOrderCompletesWithoutTransfer() {
        PetOrder order = inProgressNightOrder();
        order.setFinal_amount_wsh(BigDecimal.ZERO);
        order.setSettlement_amount_wsh(BigDecimal.ZERO);
        stubAccess(order);
        assertTrue(service().completeOrder(KEEPER_USER_ID, request("0042")).getCompleted_wsh());
        verify(accountingService, never()).transfer(any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void confirmedOrderRetrySucceedsEvenIfKeeperWentOffDuty() {
        PetOrder order = inProgressNightOrder();
        order.setCheckout_confirmed_at_wsh(LocalDateTime.now().minusMinutes(5));
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        Keeper keeper = new Keeper();
        keeper.setId_wsh(KEEPER_ID);
        keeper.setUser_id_wsh(KEEPER_USER_ID);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(keeper));

        OrderCheckoutDTO result = service().completeOrder(KEEPER_USER_ID, request("0042"));

        assertEquals(order.getCheckout_confirmed_at_wsh(), result.getCheckout_confirmed_at_wsh());
        // 已确认分支不再校验在岗
        verify(keeperAttendanceService, never()).requireKeeperOnDuty(anyLong(), anyLong());
    }

}
