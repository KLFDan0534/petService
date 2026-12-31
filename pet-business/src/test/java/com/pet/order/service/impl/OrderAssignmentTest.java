package com.pet.order.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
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
import com.pet.marketing.service.CouponService;
import com.pet.mq.MessageSender;
import com.pet.order.entity.PetOrder;
import com.pet.order.event.OrderReassignedEvent;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.mapper.PaymentMapper;
import com.pet.order.service.OrderSnapshotService;
import com.pet.order.service.OrderStatusBroadcaster;
import com.pet.pet.mapper.PetMapper;
import com.pet.system.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 负责人分配：支付后系统自动派单 / 商家改派 / 超时兜底。
 * <p>
 * 覆盖关键约束：支付成功立即按负载与评分自动派单；暂无可用看护者时保持 paid 不退款；
 * 商家只能改派已确认订单；无人可分配时超时兜底必须取消并退款。
 */
@ExtendWith(MockitoExtension.class)
class OrderAssignmentTest {

    @Mock private OrderMapper orderMapper;
    @Mock private KeeperService keeperService;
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
    @Mock private OrderStatusBroadcaster orderStatusBroadcaster;
    @Mock private MessageSender messageSender;
    @Mock private AccountingService accountingService;
    @Mock private KeeperAttendanceService keeperAttendanceService;
    @Mock private CouponService couponService;
    @Mock private BusinessHoursService businessHoursService;

    private final BusinessHoursTargetResolver resolver = new BusinessHoursTargetResolver();

    /** 默认商家为审核通过状态；个别测试在方法体内覆盖为 PENDING / REJECTED。 */
    @BeforeEach
    void stubApprovedMerchant() {
        lenient().when(merchantMapper.selectById(10L))
                .thenReturn(merchantWithStatus(StatusCode.MERCHANT_APPROVED.getValue()));
    }

    private Merchant merchantWithStatus(int status) {
        Merchant m = new Merchant();
        m.setId_wsh(10L);
        m.setStatus_wsh(status);
        return m;
    }

    @BeforeAll
    static void initMybatisPlusTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, Keeper.class);
        TableInfoHelper.initTableInfo(assistant, Merchant.class);
        TableInfoHelper.initTableInfo(assistant, PetOrder.class);
    }

    private OrderServiceImpl service() {
        return new OrderServiceImpl(
                orderMapper, petMapper, keeperMapper, merchantMapper,
                merchantService, serviceItemMapper, userMapper, orderSnapshotService,
                eventPublisher, orderStatusBroadcaster,
                messageSender, accountingService, keeperAttendanceService,
                couponService, businessHoursService, resolver, serviceCategoryMapper, keeperService);
    }

    private PetOrder unassignedPaidOrder() {
        PetOrder order = new PetOrder();
        order.setId_wsh(100L);
        order.setOrder_no_wsh("ORD-UNASSIGNED");
        order.setOwner_id_wsh(7L);
        order.setPet_id_wsh(1L);
        order.setMerchant_id_wsh(10L);
        order.setKeeper_id_wsh(null);
        order.setBilling_unit_wsh("day");
        order.setStart_date_wsh(LocalDate.now().plusDays(2));
        order.setEnd_date_wsh(LocalDate.now().plusDays(4));
        order.setStatus_wsh(OrderStatus.PAID);
        order.setFinal_amount_wsh(new BigDecimal("300.00"));
        return order;
    }

    private Keeper keeper(Long id, Long merchantId, int current, int max) {
        Keeper k = new Keeper();
        k.setId_wsh(id);
        k.setMerchant_id_wsh(merchantId);
        k.setStatus_wsh(StatusCode.KEEPER_ACTIVE.getValue());
        k.setMax_pets_wsh(max);
        k.setCurrent_pets_wsh(current);
        return k;
    }

    private void stubEmptyCandidates() {
        lenient().when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        // 第二个参数是 LambdaUpdateWrapper，与 LambdaQueryWrapper 不是同一类型，必须用 any()
        lenient().when(orderMapper.update(any(PetOrder.class), any())).thenReturn(1);
        lenient().when(keeperMapper.selectById(anyLong())).thenReturn(null);
        lenient().when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
    }

    // ============ 支付后立即自动派单 ============

    @Test
    void autoAssignPaidOrderPicksLowestLoadKeeper() {
        PetOrder order = unassignedPaidOrder();
        stubEmptyCandidates();
        when(keeperMapper.selectMaxPetsForUpdate(31L)).thenReturn(5);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        // 负载 0.8 与 0.2 两名候选人，应选中 0.2
        Keeper busy = keeper(30L, 10L, 4, 5);
        Keeper idle = keeper(31L, 10L, 1, 5);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(busy, idle));

        assertTrue(service().autoAssignPaidOrder("ORD-UNASSIGNED"));

        assertEquals(31L, order.getKeeper_id_wsh());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus_wsh());
    }

    @Test
    void autoAssignmentHonorsLowerLimitSetAfterRanking() {
        PetOrder order = unassignedPaidOrder();
        PetOrder occupied = unassignedPaidOrder();
        occupied.setId_wsh(101L);
        occupied.setStatus_wsh(OrderStatus.CONFIRMED);
        occupied.setKeeper_id_wsh(30L);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(keeper(30L, 10L, 0, 5)));
        when(keeperMapper.selectMaxPetsForUpdate(30L)).thenReturn(1);
        when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(occupied));

        assertFalse(service().autoAssignPaidOrder("ORD-UNASSIGNED"));
        verify(orderMapper, never()).update(any(PetOrder.class), any());
    }

    @Test
    void autoAssignPaidOrderKeepsPaidWhenNoCandidate() {
        PetOrder order = unassignedPaidOrder();
        stubEmptyCandidates();
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        assertFalse(service().autoAssignPaidOrder("ORD-UNASSIGNED"));

        // 立即派单失败不能取消/退款，留给接单超时链路重试
        assertEquals(OrderStatus.PAID, order.getStatus_wsh());
        assertNull(order.getKeeper_id_wsh());
        verify(orderMapper, never()).update(any(PetOrder.class), any());
        verify(couponService, never()).releaseForOrder(anyLong());
    }

    @Test
    void autoAssignPaidOrderPausesWhenMerchantNotApproved() {
        PetOrder order = unassignedPaidOrder();
        stubEmptyCandidates();
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(merchantMapper.selectById(10L))
                .thenReturn(merchantWithStatus(StatusCode.MERCHANT_PENDING.getValue()));

        assertFalse(service().autoAssignPaidOrder("ORD-UNASSIGNED"));

        assertEquals(OrderStatus.PAID, order.getStatus_wsh());
        verify(orderMapper, never()).update(any(PetOrder.class), any());
    }

    @Test
    void autoAssignPaidOrderSkipsAssignedOrder() {
        PetOrder order = unassignedPaidOrder();
        order.setKeeper_id_wsh(20L);
        order.setStatus_wsh(OrderStatus.CONFIRMED);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);

        assertFalse(service().autoAssignPaidOrder("ORD-UNASSIGNED"));
        verify(keeperMapper, never()).selectList(any(LambdaQueryWrapper.class));
    }

    // ============ 商家改派（不再支持手动指派待分配订单） ============

    @Test
    void manualAssignRejectedForUnassignedPaidOrder() {
        PetOrder order = unassignedPaidOrder();
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(merchantService.isOwner(10L, 21L)).thenReturn(true);
        when(keeperMapper.selectById(20L)).thenReturn(keeper(20L, 10L, 0, 3));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service().assignOrder(21L, "ORD-UNASSIGNED", 20L));

        assertEquals(400, error.getCode());
        assertEquals(OrderStatus.PAID, order.getStatus_wsh());
        assertNull(order.getKeeper_id_wsh());
    }

    @Test
    void assignRejectedWhenCallerIsNotMerchantOwner() {
        PetOrder order = unassignedPaidOrder();
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(merchantService.isOwner(10L, 21L)).thenReturn(false);

        BusinessException error = assertThrows(BusinessException.class,
                () -> service().assignOrder(21L, "ORD-UNASSIGNED", 20L));
        assertEquals(403, error.getCode());
    }

    // ============ 超时兜底自动分配 ============

    @Test
    void autoAssignPicksLowestLoadKeeper() {
        PetOrder order = unassignedPaidOrder();
        stubEmptyCandidates();
        when(keeperMapper.selectMaxPetsForUpdate(31L)).thenReturn(5);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        // 负载 0.8 与 0.2 两名候选人，应选中 0.2
        Keeper busy = keeper(30L, 10L, 4, 5);
        Keeper idle = keeper(31L, 10L, 1, 5);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(busy, idle));

        service().autoAcceptPaidOrderIfTimeout("ORD-UNASSIGNED");

        assertEquals(31L, order.getKeeper_id_wsh());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus_wsh());
    }

    @Test
    void autoAssignCancelsAndRefundsWhenNoCandidate() {
        PetOrder order = unassignedPaidOrder();
        order.setCoupon_id_wsh(29L);
        stubEmptyCandidates();
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        service().autoAcceptPaidOrderIfTimeout("ORD-UNASSIGNED");

        assertEquals(OrderStatus.CANCELLED, order.getStatus_wsh());
        verify(accountingService).transfer(anyLong(), eq(7L), eq(new BigDecimal("300.00")),
                eq("unassigned"), eq(100L), any(), any(), any(), any());
        verify(couponService).returnCoupon(29L, 7L, 100L);
        verify(couponService).releaseForOrder(100L);
    }

    @Test
    void autoAssignAssignsActiveKeeperWithoutQualificationLookup() {
        PetOrder order = unassignedPaidOrder();
        stubEmptyCandidates();
        when(keeperMapper.selectMaxPetsForUpdate(30L)).thenReturn(5);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(keeper(30L, 10L, 0, 5)));

        assertTrue(service().autoAcceptPaidOrderIfTimeout("ORD-UNASSIGNED"));

        // 审核通过即视为资质通过，派单只认 keeper 状态
        assertEquals(OrderStatus.CONFIRMED, order.getStatus_wsh());
        assertEquals(30L, order.getKeeper_id_wsh());
    }

    // ============ 规则 B2：审核状态与新分配 ============

    @Test
    void rejectedMerchantPausesAutoAssignmentWithoutCancellation() {
        PetOrder order = unassignedPaidOrder();
        stubEmptyCandidates();
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(merchantMapper.selectById(10L))
                .thenReturn(merchantWithStatus(StatusCode.MERCHANT_REJECTED.getValue()));

        assertFalse(service().autoAcceptPaidOrderIfTimeout("ORD-UNASSIGNED"));

        // 暂停：订单保持 PAID、未分配、未取消、未退款、未释放权益
        assertEquals(OrderStatus.PAID, order.getStatus_wsh());
        assertNull(order.getKeeper_id_wsh());
        verify(couponService, never()).releaseForOrder(anyLong());
        verify(orderMapper, never()).update(any(PetOrder.class), any());
    }

    @Test
    void assignmentResumesAfterMerchantReapproved() {
        PetOrder order = unassignedPaidOrder();
        stubEmptyCandidates();
        when(keeperMapper.selectMaxPetsForUpdate(31L)).thenReturn(5);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        Keeper idle = keeper(31L, 10L, 1, 5);
        lenient().when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(idle));

        // 审核未通过：暂停，订单保持 PAID
        when(merchantMapper.selectById(10L))
                .thenReturn(merchantWithStatus(StatusCode.MERCHANT_PENDING.getValue()));
        assertFalse(service().autoAcceptPaidOrderIfTimeout("ORD-UNASSIGNED"));
        assertEquals(OrderStatus.PAID, order.getStatus_wsh());

        // 审核恢复 APPROVED：定时兜底下一轮扫描继续原分配流程
        when(merchantMapper.selectById(10L))
                .thenReturn(merchantWithStatus(StatusCode.MERCHANT_APPROVED.getValue()));
        assertTrue(service().autoAcceptPaidOrderIfTimeout("ORD-UNASSIGNED"));
        assertEquals(31L, order.getKeeper_id_wsh());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus_wsh());
    }

    @Test
    void reassignStillAllowedWhenMerchantPending() {
        PetOrder order = unassignedPaidOrder();
        order.setStatus_wsh(OrderStatus.CONFIRMED);
        order.setKeeper_id_wsh(20L);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(keeperMapper.selectById(21L)).thenReturn(keeper(21L, 10L, 0, 3));
        when(merchantMapper.selectById(10L))
                .thenReturn(merchantWithStatus(StatusCode.MERCHANT_PENDING.getValue()));
        when(merchantService.isOwner(10L, 5L)).thenReturn(true);
        when(keeperMapper.selectMaxPetsForUpdate(21L)).thenReturn(3);
        lenient().when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(orderMapper.update(any(PetOrder.class), any())).thenReturn(1);

        // 改派属已分配订单履约维护，不受商家审核状态变化影响
        service().assignOrder(5L, "ORD-UNASSIGNED", 21L);

        assertEquals(21L, order.getKeeper_id_wsh());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus_wsh());
    }

    // ============ 改派（排班冲突时的保底手段） ============

    @Test
    void reassignMovesConfirmedOrderToAnotherKeeper() {
        PetOrder order = unassignedPaidOrder();
        order.setStatus_wsh(OrderStatus.CONFIRMED);
        order.setKeeper_id_wsh(20L);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        Keeper newKeeper = keeper(21L, 10L, 0, 3);
        when(keeperMapper.selectById(21L)).thenReturn(newKeeper);
        Merchant merchant = new Merchant();
        merchant.setId_wsh(10L);
        when(merchantMapper.selectById(10L)).thenReturn(merchant);
        when(merchantService.isOwner(10L, 5L)).thenReturn(true);
        when(keeperMapper.selectMaxPetsForUpdate(21L)).thenReturn(3);
        lenient().when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(orderMapper.update(any(PetOrder.class), any())).thenReturn(1);

        service().assignOrder(5L, "ORD-UNASSIGNED", 21L);

        assertEquals(21L, order.getKeeper_id_wsh());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus_wsh());
        verify(orderStatusBroadcaster).broadcast(order);
        verify(eventPublisher).publishEvent(new OrderReassignedEvent(100L, 20L, 21L, 5L));
    }

    @Test
    void reassignRejectedWhenOrderStillUnassigned() {
        PetOrder order = unassignedPaidOrder();
        order.setStatus_wsh(OrderStatus.CONFIRMED);
        order.setKeeper_id_wsh(null);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        Keeper newKeeper = keeper(21L, 10L, 0, 3);
        when(keeperMapper.selectById(21L)).thenReturn(newKeeper);
        Merchant merchant = new Merchant();
        merchant.setId_wsh(10L);
        when(merchantMapper.selectById(10L)).thenReturn(merchant);
        when(merchantService.isOwner(10L, 5L)).thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class,
                () -> service().assignOrder(5L, "ORD-UNASSIGNED", 21L));

        assertEquals(400, error.getCode());
    }
}
