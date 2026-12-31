package com.pet.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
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
import com.pet.common.BookingErrorCode;
import com.pet.common.BusinessException;
import com.pet.common.OrderStatus;
import com.pet.common.StatusCode;
import com.pet.finance.service.AccountingService;
import com.pet.marketing.dto.CouponDiscountResult;
import com.pet.marketing.service.CouponService;
import com.pet.mq.MessageSender;
import com.pet.order.dto.OrderCreateRequestDTO;
import com.pet.order.dto.OrderDTO;
import com.pet.order.dto.OrderReceivedRequestDTO;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.service.OrderSnapshotService;
import com.pet.order.service.OrderStatusBroadcaster;
import com.pet.order.service.impl.OrderServiceImpl;
import com.pet.pet.entity.Pet;
import com.pet.pet.mapper.PetMapper;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderCapacityAndEmploymentTest {

    @Mock private OrderMapper orderMapper;
    @Mock private KeeperService keeperService;
    @Mock private com.pet.boarding.mapper.ServiceCategoryMapper serviceCategoryMapper;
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

    @BeforeAll
    static void initMybatisPlusTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, com.pet.system.entity.User.class);
        TableInfoHelper.initTableInfo(assistant, com.pet.pet.entity.Pet.class);
        TableInfoHelper.initTableInfo(assistant, com.pet.boarding.entity.Keeper.class);
        TableInfoHelper.initTableInfo(assistant, com.pet.boarding.entity.Merchant.class);
        TableInfoHelper.initTableInfo(assistant, com.pet.boarding.entity.ServiceItem.class);
        TableInfoHelper.initTableInfo(assistant, com.pet.order.entity.PetOrder.class);
    }

    @Test
    void unassignedOrderDoesNotConsumeKeeperCapacity() {
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = start.plusDays(2);
        stubCreatePath();

        OrderDTO dto = orderService().createOrder(7L, request(start, end));

        assertEquals(OrderStatus.PENDING, dto.getStatus_wsh());
        verify(orderMapper).insert(any(PetOrder.class));
        verify(keeperService, never()).refreshCurrentPets(any());
    }

    private void stubCreatePath() {
        Pet pet = new Pet();
        pet.setId_wsh(1L);
        pet.setOwner_id_wsh(7L);
        when(petMapper.selectById(1L)).thenReturn(pet);

        ServiceItem service = new ServiceItem();
        service.setId_wsh(5L);
        service.setMerchant_id_wsh(10L);
        service.setUnit_wsh("night");
        service.setPrice_wsh(new BigDecimal("100.00"));
        service.setStatus_wsh(StatusCode.SERVICE_ENABLED.getValue());
        lenient().when(serviceItemMapper.selectById(5L)).thenReturn(service);
        lenient().when(serviceItemMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(service));
        when(merchantMapper.selectById(10L)).thenReturn(merchant(10L, 1, 1, 0));

        lenient().when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        CouponDiscountResult coupon = new CouponDiscountResult();
        coupon.setCoupon_discount_wsh(BigDecimal.ZERO);
        coupon.setFinal_amount_wsh(new BigDecimal("100"));
        lenient().when(couponService.previewForOrder(anyLong(), any(), any(), anyLong(), any()))
                .thenReturn(coupon);

        lenient().when(userMapper.selectById(7L)).thenReturn(ownerUser());
        lenient().when(merchantMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        lenient().when(petMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(pet));
        lenient().when(userMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(ownerUser()));
        lenient().doAnswer(invocation -> {
            PetOrder order = invocation.getArgument(0);
            order.setId_wsh(100L);
            order.setService_id_wsh(5L);
            return 1;
        }).when(orderMapper).insert(any(PetOrder.class));
    }

    private User ownerUser() {
        User user = new User();
        user.setId_wsh(7L);
        return user;
    }

    private PetOrder confirmedOrder() {
        PetOrder order = new PetOrder();
        order.setId_wsh(100L);
        order.setOrder_no_wsh("ORD-U4");
        order.setOwner_id_wsh(9L);
        order.setMerchant_id_wsh(10L);
        order.setKeeper_id_wsh(20L);
        order.setStart_date_wsh(LocalDate.now().plusDays(1));
        order.setEnd_date_wsh(LocalDate.now().plusDays(3));
        order.setStatus_wsh(OrderStatus.CONFIRMED);
        return order;
    }

    private Merchant merchant(Long id, int merchantStatus, int policy, int storeStatus) {
        Merchant m = new Merchant();
        m.setId_wsh(id);
        m.setStatus_wsh(merchantStatus);
        m.setFuture_booking_enabled_wsh(policy);
        m.setStore_status_wsh(storeStatus);
        m.setAddress_wsh("测试门店");
        m.setLatitude_wsh(new BigDecimal("31.2304"));
        m.setLongitude_wsh(new BigDecimal("121.4737"));
        return m;
    }

    private Keeper keeper(Integer keeperStatus) {
        Keeper k = new Keeper();
        k.setId_wsh(20L);
        k.setMerchant_id_wsh(10L);
        k.setStatus_wsh(keeperStatus);
        k.setMax_pets_wsh(3);
        return k;
    }

    private OrderCreateRequestDTO request(LocalDate start, LocalDate end) {
        OrderCreateRequestDTO dto = new OrderCreateRequestDTO();
        dto.setPet_id_wsh(1L);
        dto.setMerchant_id_wsh(10L);
        dto.setService_id_wsh(5L);
        dto.setStart_date_wsh(start);
        dto.setEnd_date_wsh(end);
        dto.setQuantity_wsh((int) java.time.temporal.ChronoUnit.DAYS.between(start, end));
        dto.setDelivery_time_wsh(start.atTime(14, 0));
        dto.setPickup_time_wsh(end.atTime(14, 30));
        return dto;
    }

    private OrderServiceImpl orderService() {
        return new OrderServiceImpl(
                orderMapper, petMapper, keeperMapper, merchantMapper,
                merchantService, serviceItemMapper, userMapper, orderSnapshotService,
                eventPublisher, orderStatusBroadcaster,
                messageSender, accountingService, keeperAttendanceService,
                couponService, businessHoursService, resolver, serviceCategoryMapper, keeperService);
    }

    private OrderReceivedRequestDTO prepareReceipt(Integer capacity) {
        PetOrder confirmed = confirmedOrder();
        confirmed.setDelivery_location_source_wsh("merchant");
        confirmed.setDelivery_latitude_wsh(BigDecimal.ONE);
        confirmed.setDelivery_longitude_wsh(BigDecimal.ONE);
        confirmed.setHandover_code_wsh("1234");
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(confirmed);
        when(orderMapper.selectByIdForUpdate(100L)).thenReturn(confirmed);

        Keeper keeper = keeper(StatusCode.KEEPER_ACTIVE.getValue());
        keeper.setUser_id_wsh(30L);
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(keeper));
        when(keeperMapper.selectMaxPetsForUpdate(20L)).thenReturn(capacity);

        OrderReceivedRequestDTO request = new OrderReceivedRequestDTO();
        request.setOrder_no_wsh("ORD-U4");
        request.setHandover_code_wsh("1234");
        request.setReceived_latitude_wsh(BigDecimal.ONE);
        request.setReceived_longitude_wsh(BigDecimal.ONE);
        return request;
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1, 1})
    void markReceivedRejectsUnknownOrFullCapacity(Integer capacity) {
        var request = prepareReceipt(capacity);
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService().markReceived(30L, request));

        assertEquals(BookingErrorCode.CAPACITY_EXCEEDED, ex.getErrorCode());
        verify(orderMapper, never()).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
    }

    @Test
    void receivingPetRefreshesCountImmediately() {
        var request = prepareReceipt(2);
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        when(orderMapper.update(any(PetOrder.class), any(LambdaUpdateWrapper.class))).thenReturn(1);
        orderService().markReceived(30L, request);
        verify(keeperService).refreshCurrentPets(20L);
    }

    @Test
    void manualReceiptAlsoChecksActualInStoreCount() {
        prepareReceipt(1);
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService().updateOrderStatus("ORD-U4", OrderStatus.RECEIVED));
        assertEquals(BookingErrorCode.CAPACITY_EXCEEDED, ex.getErrorCode());
        verify(orderMapper, never()).update(any(PetOrder.class), any(LambdaUpdateWrapper.class));
    }
}
