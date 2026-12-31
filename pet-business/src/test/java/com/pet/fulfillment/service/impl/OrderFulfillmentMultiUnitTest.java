package com.pet.fulfillment.service.impl;

import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.service.KeeperAttendanceService;
import com.pet.customer.service.ChatEventBroadcaster;
import com.pet.customer.service.ChatService;
import com.pet.fulfillment.dto.DailyStatusDTO;
import com.pet.fulfillment.vo.OrderFulfillmentOverviewVO;
import com.pet.operation.service.FileRecordService;
import com.pet.operation.service.NotificationService;
import com.pet.operation.service.impl.MinIoService;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.pet.mapper.CareRecordMapper;
import com.pet.common.BusinessException;
import com.pet.pet.dto.CareRecordRequestDTO;
import com.pet.pet.entity.CareRecord;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * U3 RED: 履约读模型 —— session/hour 订单概览必须携带计费单位/数量/单价/时长，
 * 且每日状态不得虚构多日打卡（start==end 当天仅一个必需日）。
 */
@ExtendWith(MockitoExtension.class)
class OrderFulfillmentMultiUnitTest {

    @Mock private OrderMapper orderMapper;
    @Mock private KeeperMapper keeperMapper;
    @Mock private MerchantMapper merchantMapper;
    @Mock private CareRecordMapper careRecordMapper;
    @Mock private ChatService chatService;
    @Mock private ChatEventBroadcaster chatEventBroadcaster;
    @Mock private MinIoService minIoService;
    @Mock private FileRecordService fileRecordService;
    @Mock private NotificationService notificationService;
    @Mock private KeeperAttendanceService keeperAttendanceService;
    @Mock private com.pet.mq.MessageSender messageSender;

    private OrderFulfillmentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrderFulfillmentServiceImpl(orderMapper, keeperMapper, merchantMapper,
                careRecordMapper, chatService, chatEventBroadcaster, minIoService,
                fileRecordService, notificationService, keeperAttendanceService, messageSender, null);
    }

    @Test
    void sessionOrderOverviewCarriesBillingFields() {
        LocalDate day = LocalDate.of(2026, 8, 12);
        PetOrder order = new PetOrder();
        order.setId_wsh(7L);
        order.setOwner_id_wsh(1L);
        order.setKeeper_id_wsh(2L);
        order.setMerchant_id_wsh(3L);
        order.setBilling_unit_wsh("session");
        order.setQuantity_wsh(1);
        order.setUnit_price_wsh(new BigDecimal("88.00"));
        order.setDuration_minutes_wsh(60);
        order.setStart_date_wsh(day);
        order.setEnd_date_wsh(day.plusDays(1));
        order.setTotal_amount_wsh(new BigDecimal("88.00"));
        order.setFinal_amount_wsh(new BigDecimal("88.00"));
        order.setStatus_wsh("CONFIRMED");

        when(orderMapper.selectById(7L)).thenReturn(order);
        when(careRecordMapper.selectList(org.mockito.ArgumentMatchers.any())).thenReturn(java.util.List.of());

        OrderFulfillmentOverviewVO vo = service.getOverview(1L, false, 7L);

        assertEquals("session", vo.getOrder_wsh().getBilling_unit_wsh());
        assertEquals(1, vo.getOrder_wsh().getQuantity_wsh());
        assertEquals(0, vo.getOrder_wsh().getUnit_price_wsh().compareTo(new BigDecimal("88.00")));
        assertEquals(60, vo.getOrder_wsh().getDuration_minutes_wsh());
    }

    @Test
    void sessionOrderDailyStatusHasSingleRequiredDay() {
        LocalDate day = LocalDate.of(2026, 8, 12);
        PetOrder order = new PetOrder();
        order.setId_wsh(8L);
        order.setOwner_id_wsh(1L);
        order.setKeeper_id_wsh(2L);
        order.setMerchant_id_wsh(3L);
        order.setBilling_unit_wsh("hour");
        order.setQuantity_wsh(3);
        order.setUnit_price_wsh(new BigDecimal("30.00"));
        order.setDuration_minutes_wsh(60);
        order.setStart_date_wsh(day);
        order.setEnd_date_wsh(day.plusDays(1));

        when(orderMapper.selectById(8L)).thenReturn(order);
        when(careRecordMapper.selectList(org.mockito.ArgumentMatchers.any())).thenReturn(java.util.List.of());

        DailyStatusDTO status = service.getDailyUploadStatus(1L, false, 8L);

        assertEquals(1, status.getRequired_days_wsh().size());
        assertEquals(day.toString(), status.getRequired_days_wsh().get(0));
        assertTrue(status.getRequired_days_wsh().contains("2026-08-12"));
    }

    @Test
    void keeperNullDoesNotBreakReadAccess() {
        LocalDate day = LocalDate.of(2026, 8, 12);
        PetOrder order = new PetOrder();
        order.setId_wsh(9L);
        order.setOwner_id_wsh(1L);
        order.setKeeper_id_wsh(null);
        order.setMerchant_id_wsh(3L);
        order.setBilling_unit_wsh("day");
        order.setStart_date_wsh(day);
        // end_date 是最后一个服务日（含）：2 天 = day ~ day+1
        order.setEnd_date_wsh(day.plusDays(1));

        when(orderMapper.selectById(9L)).thenReturn(order);

        Keeper k = new Keeper();
        k.setId_wsh(2L);
        k.setUser_id_wsh(5L);
        Merchant m = new Merchant();
        m.setId_wsh(3L);
        m.setUser_id_wsh(6L);
        when(merchantMapper.selectById(3L)).thenReturn(m);
        when(careRecordMapper.selectList(org.mockito.ArgumentMatchers.any())).thenReturn(java.util.List.of());

        DailyStatusDTO status = service.getDailyUploadStatus(6L, false, 9L);
        assertEquals(2, status.getRequired_days_wsh().size());
    }

    @Test
    void careRecordUploadSendsNotificationViaMqInsteadOfSyncCreate() {
        PetOrder order = new PetOrder();
        order.setId_wsh(7L);
        order.setKeeper_id_wsh(2L);
        order.setStatus_wsh("received");
        Keeper keeper = new Keeper();
        keeper.setUser_id_wsh(5L);
        when(keeperMapper.selectById(2L)).thenReturn(keeper);
        when(orderMapper.selectByIdForUpdate(7L)).thenReturn(order);
        org.mockito.Mockito.doAnswer(invocation -> {
            ((CareRecord) invocation.getArgument(0)).setId_wsh(99L);
            return 1;
        }).when(careRecordMapper).insert(org.mockito.ArgumentMatchers.any(CareRecord.class));
        CareRecordRequestDTO request = new CareRecordRequestDTO();
        request.setContent_wsh("已喂食");
        request.setImages_wsh("/minio/a.jpg");

        service.createTimelineRecord(5L, false, 7L, request);

        org.mockito.Mockito.verify(messageSender).sendCareRecordNotification(99L);
        verifyNoInteractions(notificationService);
    }

    @Test
    void photoAndTextRequiredAndCompletedOrderIsReadOnly() {
        PetOrder order = new PetOrder();
        order.setId_wsh(7L);
        order.setKeeper_id_wsh(2L);
        order.setStatus_wsh("received");
        Keeper keeper = new Keeper();
        keeper.setUser_id_wsh(5L);
        when(keeperMapper.selectById(2L)).thenReturn(keeper);
        when(orderMapper.selectByIdForUpdate(7L)).thenReturn(order);
        CareRecordRequestDTO request = new CareRecordRequestDTO();
        request.setImages_wsh("/minio/a.jpg");
        assertThrows(BusinessException.class, () -> service.createTimelineRecord(5L, false, 7L, request));
        request.setContent_wsh("已喂食");
        request.setImages_wsh(", ,");
        assertThrows(BusinessException.class, () -> service.createTimelineRecord(5L, false, 7L, request));
        verifyNoInteractions(careRecordMapper);
        request.setImages_wsh("/minio/a.jpg,/minio/b.jpg");
        CareRecord saved = service.createTimelineRecord(5L, false, 7L, request);
        assertEquals(request.getImages_wsh(), saved.getImages_wsh());
        when(careRecordMapper.selectById(9L)).thenReturn(saved);
        order.setStatus_wsh("in_progress");
        request.setContent_wsh(" ");
        assertThrows(BusinessException.class, () -> service.updateRecord(5L, false, 9L, request));
        request.setContent_wsh("已散步");
        service.createTimelineRecord(5L, false, 7L, request);
        order.setStatus_wsh("completed");
        assertThrows(BusinessException.class, () -> service.updateRecord(5L, false, 9L, request));
        assertThrows(BusinessException.class, () -> service.createTimelineRecord(5L, true, 7L, request));
        assertThrows(BusinessException.class, () -> service.createTimelineRecordWithFiles(5L, false, 7L,
                "feed", "已喂食", null, java.util.List.of(new org.springframework.mock.web.MockMultipartFile(
                        "file", "a.png", "image/png", new byte[]{1}))));
        verifyNoInteractions(minIoService);
    }

    @Test
    void earlyStartedOrderAcceptsCareRecordOnActualStartDay() {
        LocalDate orderStart = LocalDate.now().plusDays(3);
        PetOrder order = new PetOrder();
        order.setId_wsh(11L);
        order.setKeeper_id_wsh(2L);
        order.setMerchant_id_wsh(3L);
        order.setStatus_wsh("in_progress");
        order.setBilling_unit_wsh("night");
        order.setStart_date_wsh(orderStart);
        order.setEnd_date_wsh(orderStart.plusDays(1));
        order.setStarted_at_wsh(LocalDateTime.now().minusHours(1));
        Keeper keeper = new Keeper();
        keeper.setUser_id_wsh(5L);
        when(keeperMapper.selectById(2L)).thenReturn(keeper);
        when(orderMapper.selectByIdForUpdate(11L)).thenReturn(order);

        CareRecordRequestDTO request = new CareRecordRequestDTO();
        request.setType_wsh("feed");
        request.setContent_wsh("提前入住，已喂食");
        request.setImages_wsh("/minio/pet-service/care-records/11/a.jpg");

        CareRecord saved = service.createTimelineRecord(5L, false, 11L, request);

        assertEquals("feed", saved.getType_wsh());
    }

    @Test
    void outOfWindowCareUploadRejectsBeforeTouchingStorage() {
        LocalDate orderStart = LocalDate.now().plusDays(3);
        PetOrder order = new PetOrder();
        order.setId_wsh(12L);
        order.setKeeper_id_wsh(2L);
        order.setMerchant_id_wsh(3L);
        order.setStatus_wsh("in_progress");
        order.setBilling_unit_wsh("night");
        order.setStart_date_wsh(orderStart);
        order.setEnd_date_wsh(orderStart.plusDays(1));
        order.setStarted_at_wsh(LocalDateTime.now().minusHours(1));
        Keeper keeper = new Keeper();
        keeper.setUser_id_wsh(5L);
        when(keeperMapper.selectById(2L)).thenReturn(keeper);
        when(orderMapper.selectByIdForUpdate(12L)).thenReturn(order);

        MockMultipartFile photo = new MockMultipartFile("files", "a.jpg", "image/jpeg", new byte[]{1});
        String yesterday = LocalDate.now().minusDays(1) + " 10:00:00";

        assertThrows(BusinessException.class, () -> service.createTimelineRecordWithFiles(
                5L, false, 12L, "feed", "补记", yesterday, java.util.List.of(photo)));
        verifyNoInteractions(minIoService);
    }

    @Test
    void receivedOrderAcceptsCareRecordOnActualReceiveDay() {
        LocalDate orderStart = LocalDate.now().plusDays(3);
        PetOrder order = new PetOrder();
        order.setId_wsh(13L);
        order.setKeeper_id_wsh(2L);
        order.setMerchant_id_wsh(3L);
        order.setStatus_wsh("received");
        order.setBilling_unit_wsh("night");
        order.setStart_date_wsh(orderStart);
        order.setEnd_date_wsh(orderStart.plusDays(1));
        order.setReceived_at_wsh(LocalDateTime.now().minusHours(1));
        Keeper keeper = new Keeper();
        keeper.setUser_id_wsh(5L);
        when(keeperMapper.selectById(2L)).thenReturn(keeper);
        when(orderMapper.selectByIdForUpdate(13L)).thenReturn(order);

        CareRecordRequestDTO request = new CareRecordRequestDTO();
        request.setType_wsh("feed");
        request.setContent_wsh("提前接到宠物，已喂食");
        request.setImages_wsh("/minio/pet-service/care-records/13/a.jpg");

        CareRecord saved = service.createTimelineRecord(5L, false, 13L, request);

        assertEquals("feed", saved.getType_wsh());
    }

    @Test
    void overdueOrderStillServingAcceptsCareRecordToday() {
        LocalDate ended = LocalDate.now().minusDays(2);
        PetOrder order = new PetOrder();
        order.setId_wsh(14L);
        order.setKeeper_id_wsh(2L);
        order.setMerchant_id_wsh(3L);
        order.setStatus_wsh("in_progress");
        order.setBilling_unit_wsh("night");
        order.setStart_date_wsh(ended.minusDays(1));
        order.setEnd_date_wsh(ended);
        order.setReceived_at_wsh(ended.minusDays(1).atTime(10, 0));
        order.setStarted_at_wsh(ended.minusDays(1).atTime(12, 0));
        Keeper keeper = new Keeper();
        keeper.setUser_id_wsh(5L);
        when(keeperMapper.selectById(2L)).thenReturn(keeper);
        when(orderMapper.selectByIdForUpdate(14L)).thenReturn(order);

        CareRecordRequestDTO request = new CareRecordRequestDTO();
        request.setType_wsh("note");
        request.setContent_wsh("主人还没来接，今天继续照看");
        request.setImages_wsh("/minio/pet-service/care-records/14/a.jpg");

        CareRecord saved = service.createTimelineRecord(5L, false, 14L, request);

        assertEquals(LocalDate.now(), saved.getRecord_time_wsh().toLocalDate());
    }
}
