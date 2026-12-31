package com.pet.order.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.entity.ServiceCategory;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.boarding.service.BusinessHoursService;
import com.pet.boarding.service.BusinessHoursTargetResolver;
import com.pet.boarding.service.KeeperAttendanceService;
import com.pet.boarding.service.KeeperService;
import com.pet.boarding.service.MerchantService;
import com.pet.common.BusinessException;
import com.pet.common.BookingErrorCode;
import com.pet.common.StatusCode;
import com.pet.finance.service.AccountingService;
import com.pet.marketing.dto.CouponDiscountResult;
import com.pet.marketing.service.CouponService;
import com.pet.mq.MessageSender;
import com.pet.order.dto.OrderCreateRequestDTO;
import com.pet.order.dto.OrderDTO;
import com.pet.order.dto.OrderPreviewRequestDTO;
import com.pet.order.dto.OrderQuoteDTO;
import com.pet.order.dto.OrderReceivedRequestDTO;
import com.pet.order.dto.OrderSnapshotDTO;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.mapper.PaymentMapper;
import com.pet.order.service.OrderSnapshotService;
import com.pet.order.service.OrderStatusBroadcaster;
import com.pet.pet.entity.Pet;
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
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 价格预览契约：预览与下单必须给出同一个数字，且预览不得产生任何写副作用。
 * <p>
 * 这是本次重构最核心的一条不变量——「预览金额 = 扣款金额」由两者调用同一个 quoteOrder 保证，
 * 本测试用真实调用链验证这一点，而不是断言两份实现各自的中间变量。
 * <p>
 * 计价口径已统一为按夜（night）：夜数 N、离店日 D+N、提前送达不另计费。
 */
@ExtendWith(MockitoExtension.class)
class OrderPreviewTest {

    private static final Long OWNER_ID = 7L;
    private static final Long PET_ID = 1L;
    private static final Long MERCHANT_ID = 10L;
    private static final Long SERVICE_ID = 5L;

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
    @Mock private KeeperAttendanceService keeperAttendanceService;
    @Mock private CouponService couponService;
    @Mock private BusinessHoursService businessHoursService;

    private final BusinessHoursTargetResolver resolver = new BusinessHoursTargetResolver();

    @BeforeAll
    static void initMybatisPlusTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, Pet.class);
        TableInfoHelper.initTableInfo(assistant, Merchant.class);
        TableInfoHelper.initTableInfo(assistant, ServiceItem.class);
        TableInfoHelper.initTableInfo(assistant, PetOrder.class);
        TableInfoHelper.initTableInfo(assistant, Keeper.class);
    }

    private OrderServiceImpl service() {
        return new OrderServiceImpl(
                orderMapper, petMapper, keeperMapper, merchantMapper,
                merchantService, serviceItemMapper, userMapper, orderSnapshotService,
                eventPublisher, orderStatusBroadcaster,
                messageSender, accountingService, keeperAttendanceService,
                couponService, businessHoursService, resolver, serviceCategoryMapper, keeperService);
    }

    private ServiceItem serviceItem(String unit, String price) {
        ServiceItem s = new ServiceItem();
        s.setId_wsh(SERVICE_ID);
        s.setMerchant_id_wsh(MERCHANT_ID);
        s.setUnit_wsh(unit);
        s.setPrice_wsh(new BigDecimal(price));
        s.setStatus_wsh(StatusCode.SERVICE_ENABLED.getValue());
        return s;
    }

    private void stubCommon(ServiceItem serviceItem) {
        Pet pet = new Pet();
        pet.setId_wsh(PET_ID);
        pet.setOwner_id_wsh(OWNER_ID);
        lenient().when(petMapper.selectById(PET_ID)).thenReturn(pet);
        Pet pet2 = new Pet();
        pet2.setId_wsh(PET_ID + 1);
        pet2.setOwner_id_wsh(OWNER_ID);
        lenient().when(petMapper.selectById(PET_ID + 1)).thenReturn(pet2);

        Merchant merchant = new Merchant();
        merchant.setId_wsh(MERCHANT_ID);
        merchant.setStatus_wsh(StatusCode.MERCHANT_APPROVED.getValue());
        merchant.setFuture_booking_enabled_wsh(1);
        merchant.setAddress_wsh("测试门店");
        merchant.setLatitude_wsh(new BigDecimal("31.2304"));
        merchant.setLongitude_wsh(new BigDecimal("121.4737"));
        lenient().when(merchantMapper.selectById(MERCHANT_ID)).thenReturn(merchant);
        lenient().when(serviceItemMapper.selectById(SERVICE_ID)).thenReturn(serviceItem);

        lenient().when(couponService.previewForOrder(anyLong(), any(), any(), anyLong(), any()))
                .thenAnswer(inv -> {
                    BigDecimal base = inv.getArgument(2);
                    CouponDiscountResult r = new CouponDiscountResult();
                    r.setCoupon_discount_wsh(BigDecimal.ZERO);
                    r.setFinal_amount_wsh(base);
                    return r;
                });


        // 冲突查询默认无冲突
        lenient().when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
    }

    /** 入住日统一取「后天」，避免与「送达必须晚于当前时间」冲突。 */
    private LocalDate checkin() {
        return LocalDate.now().plusDays(2);
    }

    private OrderPreviewRequestDTO nightPreview(LocalDate checkinDate, int nights,
                                                LocalDateTime delivery, LocalDateTime pickup) {
        OrderPreviewRequestDTO r = new OrderPreviewRequestDTO();
        r.setPet_id_wsh(PET_ID);
        r.setService_id_wsh(SERVICE_ID);
        r.setMerchant_id_wsh(MERCHANT_ID);
        r.setBilling_unit_wsh("night");
        r.setStart_date_wsh(checkinDate);
        r.setQuantity_wsh(nights);
        r.setDelivery_time_wsh(delivery);
        r.setPickup_time_wsh(pickup);
        return r;
    }

    private OrderCreateRequestDTO nightCreate(LocalDate checkinDate, int nights,
                                              LocalDateTime delivery, LocalDateTime pickup) {
        OrderCreateRequestDTO create = new OrderCreateRequestDTO();
        create.setPet_id_wsh(PET_ID);
        create.setService_id_wsh(SERVICE_ID);
        create.setMerchant_id_wsh(MERCHANT_ID);
        create.setBilling_unit_wsh("night");
        create.setStart_date_wsh(checkinDate);
        create.setQuantity_wsh(nights);
        create.setDelivery_time_wsh(delivery);
        create.setPickup_time_wsh(pickup);
        create.setEmergency_contact_name_wsh("赵测试");
        create.setEmergency_contact_phone_wsh("13800001009");
        return create;
    }

    // ============ Category-enabled booking gate (P0-1) ============

    @Test
    void disabledCategoryRejectedAtPreview() {
        ServiceItem s = serviceItem("night", "150.00");
        s.setCategory_id_wsh(3L);
        stubCommon(s);
        ServiceCategory disabled = new ServiceCategory();
        disabled.setId_wsh(3L);
        disabled.setStatus_wsh(StatusCode.SERVICE_DISABLED.getValue());
        lenient().when(serviceCategoryMapper.selectById(3L)).thenReturn(disabled);

        LocalDate d = checkin();
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service().previewOrder(OWNER_ID,
                        nightPreview(d, 3, d.atTime(11, 0), d.plusDays(3).atTime(14, 30))));
        assertEquals(400, ex.getCode());
        assertEquals(BookingErrorCode.SERVICE_OFF_SHELF, ex.getErrorCode());
    }

    @Test
    void enabledCategoryAllowsPreview() {
        ServiceItem s = serviceItem("night", "150.00");
        s.setCategory_id_wsh(3L);
        stubCommon(s);
        ServiceCategory enabled = new ServiceCategory();
        enabled.setId_wsh(3L);
        enabled.setStatus_wsh(StatusCode.SERVICE_ENABLED.getValue());
        lenient().when(serviceCategoryMapper.selectById(3L)).thenReturn(enabled);

        LocalDate d = checkin();
        assertDoesNotThrow(() -> service().previewOrder(OWNER_ID,
                nightPreview(d, 3, d.atTime(11, 0), d.plusDays(3).atTime(14, 30))));
    }

    @Test
    void serviceWithoutCategorySkipsCategoryLookup() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        assertDoesNotThrow(() -> service().previewOrder(OWNER_ID,
                nightPreview(d, 3, d.atTime(11, 0), d.plusDays(3).atTime(14, 30))));
        verify(serviceCategoryMapper, never()).selectById(any());
    }

    // ============ 按夜计价 ============

    @Test
    void nightPreviewChargesOnlyBookedNights() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        OrderQuoteDTO q = service().previewOrder(OWNER_ID,
                nightPreview(d, 3, d.atTime(11, 0), d.plusDays(3).atTime(14, 30)));

        assertEquals("night", q.getBilling_unit_wsh());
        assertEquals(3, q.getBooked_nights_wsh());
        assertEquals(3, q.getQuantity_wsh());
        // 450 + 3 小时 × (150/24) = 450.00
        assertEquals(new BigDecimal("450.00"), q.getTotal_amount_wsh());
        assertEquals(new BigDecimal("450.00"), q.getFinal_amount_wsh());
        assertEquals(d.plusDays(3).atTime(14, 0), q.getStandard_checkout_at_wsh());
        assertEquals(d.plusDays(3).atTime(14, 30), q.getFree_checkout_until_wsh());
        // 预约在免费截止时刻，预估晚接为 0
    }

    @Test
    void nightEarlyArrivalKeepsPriceAndCheckoutDate() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        OrderQuoteDTO q = service().previewOrder(OWNER_ID,
                nightPreview(d, 3, d.atTime(10, 59, 59), d.plusDays(3).atTime(14, 30)));

        assertEquals(3, q.getBooked_nights_wsh());
        assertEquals(new BigDecimal("450.00"), q.getTotal_amount_wsh());
        // 提前送达不改变离店日期
        assertEquals(d.plusDays(3), q.getEnd_date_wsh());
        assertEquals(d.plusDays(3).atTime(14, 0), q.getStandard_checkout_at_wsh());
    }

    @Test
    void nightPreviewDoesNotPrepayOvertime() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        // 预约 16:00 接走：预估 2 小时，但本次预付与 14:30 接走完全相同
        OrderQuoteDTO late = service().previewOrder(OWNER_ID,
                nightPreview(d, 3, d.atTime(14, 0), d.plusDays(3).atTime(16, 0)));
        OrderQuoteDTO normal = service().previewOrder(OWNER_ID,
                nightPreview(d, 3, d.atTime(14, 0), d.plusDays(3).atTime(14, 30)));

        assertEquals(new BigDecimal("450.00"), late.getFinal_amount_wsh());
        assertEquals(normal.getFinal_amount_wsh(), late.getFinal_amount_wsh());
    }

    @Test
    void nightRejectsZeroNights() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        BusinessException ex = assertThrows(BusinessException.class, () -> service().previewOrder(OWNER_ID,
                nightPreview(d, 0, d.atTime(14, 0), d.plusDays(1).atTime(14, 30))));
        assertEquals(400, ex.getCode());
    }

    @Test
    void nightRejectsPickupOutsideCheckoutDate() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        // 3 夜的离店日是 D+3；把接走时间推到 D+4 必须拒绝（想多住应增加夜数）
        BusinessException ex = assertThrows(BusinessException.class, () -> service().previewOrder(OWNER_ID,
                nightPreview(d, 3, d.atTime(14, 0), d.plusDays(4).atTime(14, 0))));
        assertEquals(400, ex.getCode());
    }

    @Test
    void nightRejectsDeliveryNotOnCheckinDate() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        BusinessException ex = assertThrows(BusinessException.class, () -> service().previewOrder(OWNER_ID,
                nightPreview(d, 3, d.plusDays(1).atTime(14, 0), d.plusDays(3).atTime(14, 30))));
        assertEquals(400, ex.getCode());
    }

    @Test
    void nightRejectsEndDateNotMatchingDerivedCheckout() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        OrderPreviewRequestDTO r = nightPreview(d, 3, d.atTime(14, 0), d.plusDays(3).atTime(14, 30));
        r.setEnd_date_wsh(d.plusDays(2));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service().previewOrder(OWNER_ID, r));
        assertEquals(400, ex.getCode());
    }

    @Test
    void nightPreviewAndCreateReturnSameAmount() {
        stubCommon(serviceItem("night", "100.00"));
        PetOrder[] inserted = new PetOrder[1];
        lenient().when(orderMapper.insert(any(PetOrder.class))).thenAnswer(inv -> {
            PetOrder o = inv.getArgument(0);
            o.setId_wsh(920L);
            inserted[0] = o;
            return 1;
        });
        User owner = new User();
        owner.setId_wsh(OWNER_ID);
        lenient().when(userMapper.selectById(OWNER_ID)).thenReturn(owner);

        LocalDate d = checkin();
        LocalDateTime delivery = d.atTime(13, 0);
        LocalDateTime pickup = d.plusDays(1).atTime(14, 30);

        OrderQuoteDTO quote = service().previewOrder(OWNER_ID, nightPreview(d, 1, delivery, pickup));
        OrderDTO order = service().createOrder(OWNER_ID, nightCreate(d, 1, delivery, pickup));

        // AE18：提前送达仍按一晚计价 = 100.00
        assertEquals(new BigDecimal("100.00"), quote.getTotal_amount_wsh());
        assertEquals("测试门店", quote.getMerchant_address_wsh());
        assertEquals(quote.getTotal_amount_wsh(), order.getTotal_amount_wsh());
        assertEquals(quote.getFinal_amount_wsh(), order.getFinal_amount_wsh());
        assertEquals(1, order.getQuantity_wsh());
        assertEquals(d.plusDays(1), order.getEnd_date_wsh());
        // 无需客户端传入地点，两个交接环节均固定到服务所属门店。
        assertEquals("测试门店", inserted[0].getDelivery_address_wsh());
        assertEquals("测试门店", inserted[0].getPickup_address_wsh());
        assertEquals(new BigDecimal("31.2304"), inserted[0].getDelivery_latitude_wsh());
        assertEquals(new BigDecimal("121.4737"), inserted[0].getDelivery_longitude_wsh());
        assertEquals(inserted[0].getDelivery_latitude_wsh(), inserted[0].getPickup_latitude_wsh());
        assertEquals(inserted[0].getDelivery_longitude_wsh(), inserted[0].getPickup_longitude_wsh());
        assertEquals("merchant", inserted[0].getDelivery_location_source_wsh());
        assertEquals("merchant", inserted[0].getPickup_location_source_wsh());
        // 接走码与送达码是两套独立凭证（DTO 不外泄，直接检查落库实体）
        assertEquals(4, inserted[0].getPickup_code_wsh().length());
        assertEquals(4, inserted[0].getHandover_code_wsh().length());
        assertNotEquals(inserted[0].getHandover_code_wsh(), inserted[0].getPickup_code_wsh());
    }

    @Test
    void previousOwnerLocationsNeverBecomeTheHandoverAddress() {
        PetOrder order = new PetOrder();
        order.setId_wsh(1L);
        order.setPet_id_wsh(PET_ID);
        order.setOwner_id_wsh(OWNER_ID);
        order.setMerchant_id_wsh(MERCHANT_ID);
        order.setDelivery_address_wsh("旧住址");
        order.setPickup_address_wsh("旧住址");
        order.setDelivered_address_wsh("旧住址");
        order.setDelivery_latitude_wsh(BigDecimal.TEN);
        order.setPickup_longitude_wsh(BigDecimal.ONE);
        Merchant store = new Merchant();
        store.setId_wsh(MERCHANT_ID);
        store.setAddress_wsh("改址后门店");
        when(merchantMapper.selectList(any())).thenReturn(List.of(store));
        var snapshot = new OrderSnapshotDTO();
        snapshot.setMerchant_snapshot_wsh(Map.of("address_wsh", "下单时门店"));
        when(orderSnapshotService.findDTOMapByOrderIds(Set.of(1L))).thenReturn(Map.of(1L, snapshot));

        var dto = service().toDTOEnriched(order);
        assertEquals("下单时门店", dto.getMerchant_address_wsh());
        var json = new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(dto);
        assertFalse(json.toString().contains("旧住址"));
        assertFalse(json.has("delivery_latitude_wsh"));
        assertFalse(json.has("pickup_longitude_wsh"));
        snapshot.setMerchant_snapshot_wsh(Map.of("address_wsh", "  "));
        assertEquals("改址后门店", service().toDTOEnriched(order).getMerchant_address_wsh());
    }

    @Test
    void handoverChecksTheStoreForLegacyOrdersAndTheFrozenPointForNewOnes() {
        var order = new PetOrder();
        order.setId_wsh(1L);
        order.setMerchant_id_wsh(MERCHANT_ID);
        order.setKeeper_id_wsh(20L);
        when(keeperMapper.selectMaxPetsForUpdate(20L)).thenReturn(2);
        order.setStatus_wsh(com.pet.common.OrderStatus.CONFIRMED);
        order.setHandover_code_wsh("1234");
        order.setDelivery_latitude_wsh(BigDecimal.TEN);
        order.setDelivery_longitude_wsh(BigDecimal.TEN);
        var store = new Merchant();
        store.setId_wsh(MERCHANT_ID);
        store.setLatitude_wsh(BigDecimal.ONE);
        store.setLongitude_wsh(BigDecimal.ONE);
        when(orderMapper.selectOne(any())).thenReturn(order);
        when(orderMapper.selectByIdForUpdate(1L)).thenReturn(order);
        when(merchantMapper.selectOne(any())).thenReturn(store);
        when(merchantMapper.selectById(MERCHANT_ID)).thenReturn(store);
        when(orderMapper.update(any(PetOrder.class), any())).thenReturn(1);
        var request = new OrderReceivedRequestDTO();
        request.setOrder_no_wsh("legacy");
        request.setHandover_code_wsh("1234");
        request.setReceived_latitude_wsh(BigDecimal.TEN);
        request.setReceived_longitude_wsh(BigDecimal.TEN);
        var orders = service();
        assertThrows(BusinessException.class, () -> orders.markReceived(7L, request));
        request.setReceived_latitude_wsh(BigDecimal.ONE);
        request.setReceived_longitude_wsh(BigDecimal.ONE);
        orders.markReceived(7L, request);
        assertEquals(com.pet.common.OrderStatus.RECEIVED, order.getStatus_wsh());

        order.setStatus_wsh(com.pet.common.OrderStatus.CONFIRMED);
        order.setDelivery_location_source_wsh("merchant");
        assertThrows(BusinessException.class, () -> orders.markReceived(7L, request));
        request.setReceived_latitude_wsh(BigDecimal.TEN);
        request.setReceived_longitude_wsh(BigDecimal.TEN);
        orders.markReceived(7L, request);
        assertEquals(com.pet.common.OrderStatus.RECEIVED, order.getStatus_wsh());
    }

    @Test
    void invalidMerchantCoordinatesRejectOrderCreation() {
        stubCommon(serviceItem("night", "100.00"));
        merchantMapper.selectById(MERCHANT_ID).setLatitude_wsh(new BigDecimal("91"));
        LocalDate d = checkin();
        var request = nightCreate(d, 1, d.atTime(13, 0), d.plusDays(1).atTime(14, 30));
        assertThrows(BusinessException.class, () -> service().createOrder(OWNER_ID, request));
        verify(orderMapper, never()).insert(any(PetOrder.class));
    }

    @Test
    void coordinatesAloneCannotReplaceTheStoreAddress() {
        stubCommon(serviceItem("night", "100.00"));
        merchantMapper.selectById(MERCHANT_ID).setAddress_wsh("  ");
        LocalDate d = checkin();
        var request = nightCreate(d, 1, d.atTime(13, 0), d.plusDays(1).atTime(14, 30));
        var error = assertThrows(BusinessException.class, () -> service().createOrder(OWNER_ID, request));
        assertEquals("该门店未配置地址或位置坐标，暂不可下单", error.getMessage());
        verify(orderMapper, never()).insert(any(PetOrder.class));
    }

    @Test
    void previewProducesNoWriteSideEffects() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        service().previewOrder(OWNER_ID, nightPreview(d, 1, d.atTime(14, 0), d.plusDays(1).atTime(14, 30)));

        // 预览绝不能建单、锁券、锁会员权益、发广播、排超时
        verify(orderMapper, never()).insert(any(PetOrder.class));
        verify(couponService, never()).lockForOrder(anyLong(), any(), anyLong(), any(), any());
        verify(orderSnapshotService, never()).createForOrder(any(), any(), any(), any(), any(), any());
        verify(orderStatusBroadcaster, never()).broadcast(any());
    }

    @Test
    void previewRejectsPetOwnedByOthers() {
        stubCommon(serviceItem("night", "150.00"));
        Pet other = new Pet();
        other.setId_wsh(PET_ID);
        other.setOwner_id_wsh(999L);
        lenient().when(petMapper.selectById(PET_ID)).thenReturn(other);

        LocalDate d = checkin();
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service().previewOrder(OWNER_ID,
                        nightPreview(d, 1, d.atTime(14, 0), d.plusDays(1).atTime(14, 30))));
        assertEquals(403, ex.getCode());
    }

    @Test
    void previewReportsPriceChangeWhenExpectedPriceDiffers() {
        stubCommon(serviceItem("night", "150.00"));
        LocalDate d = checkin();
        OrderPreviewRequestDTO r = nightPreview(d, 1, d.atTime(14, 0), d.plusDays(1).atTime(14, 30));
        r.setExpected_unit_price_wsh(new BigDecimal("140.00"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service().previewOrder(OWNER_ID, r));
        assertEquals(400, ex.getCode());
    }

    /** 有券时，预览与下单的每一个金额字段都必须一致（此时 final != total）。 */
    @Test
    void previewAndCreateAgreeWhenCouponApplies() {
        stubCommon(serviceItem("night", "150.00"));
        lenient().when(couponService.previewForOrder(anyLong(), any(), any(), anyLong(), any()))
                .thenAnswer(inv -> {
                    BigDecimal base = inv.getArgument(2);
                    CouponDiscountResult r = new CouponDiscountResult();
                    r.setCoupon_discount_wsh(new BigDecimal("10.00"));
                    r.setFinal_amount_wsh(base.subtract(new BigDecimal("10.00")));
                    return r;
                });
        lenient().when(orderMapper.insert(any(PetOrder.class))).thenAnswer(inv -> {
            PetOrder o = inv.getArgument(0);
            o.setId_wsh(901L);
            return 1;
        });
        User owner = new User();
        owner.setId_wsh(OWNER_ID);
        lenient().when(userMapper.selectById(OWNER_ID)).thenReturn(owner);

        LocalDate d = checkin();
        LocalDateTime delivery = d.atTime(14, 0);
        LocalDateTime pickup = d.plusDays(3).atTime(14, 30);

        OrderQuoteDTO quote = service().previewOrder(OWNER_ID, nightPreview(d, 3, delivery, pickup));
        OrderDTO order = service().createOrder(OWNER_ID, nightCreate(d, 3, delivery, pickup));

        assertEquals(new BigDecimal("450.00"), quote.getTotal_amount_wsh());
        assertEquals(new BigDecimal("440.00"), quote.getFinal_amount_wsh());
        assertEquals(new BigDecimal("10.00"), quote.getCoupon_discount_wsh());

        assertEquals(quote.getTotal_amount_wsh(), order.getTotal_amount_wsh());
        assertEquals(quote.getFinal_amount_wsh(), order.getFinal_amount_wsh());
        assertEquals(quote.getCoupon_discount_wsh(), order.getCoupon_discount_wsh());
        assertEquals(quote.getQuantity_wsh(), order.getQuantity_wsh());
        assertEquals(new BigDecimal("10.00"), quote.getDiscount_wsh());
        assertEquals(quote.getDiscount_wsh(), order.getDiscount_wsh());
        assertEquals(quote.getFinal_amount_wsh(), order.getSettlement_amount_wsh());
        // 时间字段逐项比对：把 Quote 里相邻的 LocalDateTime 参数写错位就会红
        assertEquals(quote.getStart_date_wsh(), order.getStart_date_wsh());
        assertEquals(quote.getEnd_date_wsh(), order.getEnd_date_wsh());
        assertEquals(quote.getDelivery_time_wsh(), order.getDelivery_time_wsh());
        assertEquals(quote.getPickup_time_wsh(), order.getPickup_time_wsh());
    }

    /** 单笔下单不要求指定看护者：不传 keeper 时订单进入待分配池（keeper_id_wsh == null）。 */
    @Test
    void createOrderWithoutKeeperEntersAssignmentPool() {
        stubCommon(serviceItem("night", "150.00"));
        lenient().when(orderMapper.insert(any(PetOrder.class))).thenAnswer(inv -> {
            PetOrder o = inv.getArgument(0);
            o.setId_wsh(910L);
            return 1;
        });
        User owner = new User();
        owner.setId_wsh(OWNER_ID);
        lenient().when(userMapper.selectById(OWNER_ID)).thenReturn(owner);

        LocalDate d = checkin();
        OrderCreateRequestDTO request = nightCreate(d, 1, d.atTime(14, 0), d.plusDays(1).atTime(14, 30));

        OrderDTO order = service().createOrder(OWNER_ID, request);

        assertNull(order.getKeeper_id_wsh());
        assertEquals(new BigDecimal("150.00"), order.getFinal_amount_wsh());
        assertEquals(1, order.getQuantity_wsh());
        assertEquals(d.plusDays(1), order.getEnd_date_wsh());
    }

    @Test
    void overdueInStoreOrderDoesNotBlockFuturePetBooking() {
        stubCommon(serviceItem("night", "100.00"));
        LocalDate d = checkin();
        PetOrder stuck = new PetOrder();
        stuck.setStatus_wsh("in_progress");
        stuck.setBilling_unit_wsh("night");
        stuck.setQuantity_wsh(1);
        stuck.setStart_date_wsh(d.minusDays(3));
        stuck.setEnd_date_wsh(d.minusDays(2));
        stuck.setDelivery_time_wsh(d.minusDays(3).atTime(14, 0));
        stuck.setPickup_time_wsh(d.minusDays(2).atTime(14, 0));
        org.mockito.Mockito.when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(stuck));
        lenient().when(orderMapper.insert(any(PetOrder.class))).thenAnswer(inv -> {
            PetOrder o = inv.getArgument(0);
            o.setId_wsh(911L);
            return 1;
        });
        User owner = new User();
        owner.setId_wsh(OWNER_ID);
        lenient().when(userMapper.selectById(OWNER_ID)).thenReturn(owner);

        var start = d.atTime(14, 0);
        var end = d.plusDays(1).atTime(14, 0);
        assertDoesNotThrow(() -> service().previewOrder(OWNER_ID, nightPreview(d, 1, start, end)));
        assertDoesNotThrow(() -> service().createOrder(OWNER_ID, nightCreate(d, 1, start, end)));
    }

    @Test
    void overlappingPetBookingRejectsBothPreviewAndCreation() {
        stubCommon(serviceItem("night", "100.00"));
        LocalDate d = checkin();
        PetOrder existing = new PetOrder();
        existing.setStatus_wsh("paid");
        existing.setBilling_unit_wsh("night");
        existing.setQuantity_wsh(2);
        existing.setStart_date_wsh(d);
        org.mockito.Mockito.when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(existing));
        var start = d.atTime(14, 0);
        var end = d.plusDays(1).atTime(14, 30);
        assertEquals(409, assertThrows(BusinessException.class, () -> service().previewOrder(OWNER_ID, nightPreview(d, 1, start, end))).getCode());
        assertEquals(409, assertThrows(BusinessException.class, () -> service().createOrder(OWNER_ID, nightCreate(d, 1, start, end))).getCode());
        verify(orderMapper, never()).insert(any(PetOrder.class));
    }
}
