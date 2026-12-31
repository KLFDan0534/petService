package com.pet.admin;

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
import com.pet.boarding.service.KeeperService;
import com.pet.boarding.service.MerchantService;
import com.pet.common.BusinessException;
import com.pet.common.OrderStatus;
import com.pet.common.StatusCode;
import com.pet.finance.service.AccountingService;
import com.pet.finance.service.WalletService;
import com.pet.marketing.service.CouponService;
import com.pet.mq.MessageSender;
import com.pet.order.dto.OrderCompleteRequestDTO;
import com.pet.order.entity.Payment;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.mapper.PaymentMapper;
import com.pet.order.service.OrderSnapshotService;
import com.pet.order.service.OrderStatusBroadcaster;
import com.pet.order.service.impl.OrderServiceImpl;
import com.pet.order.service.impl.PaymentServiceImpl;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 验证接走码、重复确认和两套建表脚本的接走字段。 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderCheckoutIntegrationTest {

    private static final Long OWNER_ID = 7L;
    private static final Long KEEPER_USER_ID = 30L;
    private static final Long KEEPER_ID = 20L;
    private static final Long MERCHANT_ID = 10L;
    private static final Long ORDER_ID = 100L;
    private static final String ORDER_NO = "ORD-IT-CHECKOUT";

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
    @Mock private QualificationService qualificationService;
    @Mock private OrderStatusBroadcaster orderStatusBroadcaster;
    @Mock private MessageSender messageSender;
    @Mock private AccountingService accountingService;
    @Mock private WalletService walletService;
    @Mock private KeeperAttendanceService keeperAttendanceService;
    @Mock private CouponService couponService;
    @Mock private BusinessHoursService businessHoursService;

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

    private OrderServiceImpl orderService() {
        return new OrderServiceImpl(
                orderMapper, petMapper, keeperMapper, merchantMapper,
                merchantService, serviceItemMapper, userMapper, orderSnapshotService,
                eventPublisher, orderStatusBroadcaster,
                messageSender, accountingService, keeperAttendanceService,
                couponService, businessHoursService, resolver, serviceCategoryMapper, keeperService);
    }

    private PetOrder nightOrderInProgress() {
        PetOrder order = new PetOrder();
        order.setId_wsh(ORDER_ID);
        order.setOrder_no_wsh(ORDER_NO);
        order.setOwner_id_wsh(OWNER_ID);
        order.setPet_id_wsh(1L);
        order.setKeeper_id_wsh(KEEPER_ID);
        order.setMerchant_id_wsh(MERCHANT_ID);
        order.setBilling_unit_wsh("night");
        order.setQuantity_wsh(3);
        order.setUnit_price_wsh(new BigDecimal("150.00"));
        order.setStart_date_wsh(LocalDate.now().minusDays(5));
        order.setEnd_date_wsh(LocalDate.now().minusDays(2));
        order.setDelivery_time_wsh(LocalDate.now().minusDays(5).atTime(14, 0));
        order.setPickup_time_wsh(LocalDate.now().minusDays(2).atTime(14, 30));
        order.setTotal_amount_wsh(new BigDecimal("450.00"));
        order.setFinal_amount_wsh(new BigDecimal("450.00"));
        order.setHandover_code_wsh("1234");
        order.setPickup_code_wsh("0007");
        order.setStatus_wsh(OrderStatus.IN_PROGRESS);
        order.setCreated_at_wsh(LocalDateTime.now().minusDays(6));
        return order;
    }

    private void stubShared(PetOrder order) {
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(orderMapper.selectByIdForUpdate(ORDER_ID)).thenReturn(order);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);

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

        when(accountingService.systemUserId()).thenReturn(1L);
    }

    private OrderCompleteRequestDTO checkoutRequest(String code) {
        OrderCompleteRequestDTO dto = new OrderCompleteRequestDTO();
        dto.setOrder_no_wsh(ORDER_NO);
        dto.setPickup_code_wsh(code);
        return dto;
    }

    @Test
    void lateCheckoutAndRetrySettleOnlyOnceAtPaidPrice() {
        PetOrder order = nightOrderInProgress();
        stubShared(order);
        var service = orderService();
        var result = service.completeOrder(KEEPER_USER_ID, checkoutRequest("0007"));
        assertTrue(result.getCompleted_wsh());
        var retry = service.completeOrder(KEEPER_USER_ID, checkoutRequest("0007"));
        assertEquals(result.getCheckout_confirmed_at_wsh(), retry.getCheckout_confirmed_at_wsh());
        verify(keeperService).refreshCurrentPets(KEEPER_ID);
        verify(accountingService).transfer(eq(1L), eq(99L), eq(new BigDecimal("450.00")),
                eq("settlement"), eq(ORDER_ID), any(), any(), any(), any());
        verify(paymentMapper, never()).insert(any(Payment.class));
    }

    @Test
    void wrongPickupCodeDoesNotCreateAnyPayment() {
        PetOrder order = nightOrderInProgress();
        stubShared(order);

        assertThrowsBusiness(() -> orderService().completeOrder(KEEPER_USER_ID, checkoutRequest("9999")));

        verify(paymentMapper, never()).insert(any(Payment.class));
        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus_wsh());
    }

    private void assertThrowsBusiness(Runnable action) {
        try {
            action.run();
            throw new AssertionError("expected BusinessException");
        } catch (BusinessException expected) {
            assertEquals(400, expected.getCode());
        }
    }

    // ============ schema 一致性：MySQL 与 H2 同步 ============

    @Test
    void mysqlAndH2SchemasDeclareSameCheckoutColumns() throws Exception {
        String mysql = read("src/main/resources/db/schema.sql");
        String h2 = read("src/main/resources/h2-schema.sql");

        for (String column : new String[]{
                "pickup_code_wsh", "checkout_confirmed_at_wsh"}) {
            assertTrue(mysql.contains(column), "MySQL schema 缺少 " + column);
            assertTrue(h2.contains(column), "H2 schema 缺少 " + column);
        }
        assertTrue(mysql.contains("purpose_wsh"), "MySQL payment_wsh 缺少 purpose_wsh");
        assertTrue(h2.contains("purpose_wsh"), "H2 payment_wsh 缺少 purpose_wsh");
        // 未指定支付用途时，默认按普通订单处理
        assertTrue(mysql.contains("purpose_wsh` VARCHAR(32) NOT NULL DEFAULT 'order'"));
        assertTrue(h2.contains("purpose_wsh` VARCHAR(32) NOT NULL DEFAULT 'order'"));
    }

    private String read(String relativePath) throws Exception {
        // 测试工作目录是模块目录（pet-admin），同时兼容从仓库根目录运行的情况
        Path path = Path.of(relativePath);
        if (!Files.exists(path)) {
            path = Path.of("pet-admin").resolve(relativePath);
        }
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
