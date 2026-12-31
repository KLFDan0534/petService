package com.pet.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.common.BusinessException;
import com.pet.customer.dto.ComplaintCreateRequestDTO;
import com.pet.customer.dto.ComplaintDTO;
import com.pet.customer.dto.ComplaintEvidenceDTO;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.entity.ChatMessage;
import com.pet.customer.entity.Ticket;
import com.pet.customer.entity.TicketMessage;
import com.pet.customer.mapper.ChatMessageMapper;
import com.pet.customer.mapper.TicketMapper;
import com.pet.customer.mapper.TicketMessageMapper;
import com.pet.customer.service.impl.ComplaintServiceImpl;
import com.pet.mq.MessageSender;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.pet.entity.CareRecord;
import com.pet.pet.mapper.CareRecordMapper;
import com.pet.pet.mapper.PetMapper;
import com.pet.system.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 投诉业务契约。
 * <p>
 * 覆盖：创建校验（归属/防滥用/目标归属）、仅管理员处理、
 * 历史留言可见性、受理、处理状态机（D1 守卫与幂等）、通知只发一次（D2）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("投诉业务契约")
class ComplaintServiceTest {

    private static final long OWNER_ID = 10L;
    private static final long ORDER_ID = 100L;
    private static final long MERCHANT_ID = 30L;
    private static final long CUSTOMER_SERVICE_USER_ID = 40L;
    private static final long ADMIN_ID = 1L;
    private static final long STRANGER_ID = 99L;

    @Mock private TicketMapper ticketMapper;
    @Mock private TicketMessageMapper ticketMessageMapper;
    @Mock private UserMapper userMapper;
    @Mock private NotificationService notificationService;
    @Mock private OrderMapper orderMapper;
    @Mock private ChatMessageMapper chatMessageMapper;
    @Mock private CareRecordMapper careRecordMapper;
    @Mock private MerchantMapper merchantMapper;
    @Mock private KeeperMapper keeperMapper;
    @Mock private ServiceItemMapper serviceItemMapper;
    @Mock private PetMapper petMapper;
    @Mock private MessageSender messageSender;
    @Mock private com.pet.operation.service.RoleRecipientResolver recipients;
    @Mock private com.pet.operation.service.FileRecordService files;

    @BeforeEach
    void setUp() {
        lenient().when(ticketMapper.casUpdateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(1);
    }

    // ── 创建 ────────────────────────────────────────────────

    @Test
    void migratedComplaintUsesInternalIdForStorageAndOriginalIdForRepliesAndQueue() {
        Ticket issue = merchantComplaint(MERCHANT_ID);
        issue.setId_wsh(90L);
        issue.setLegacy_complaint_id_wsh(1L);
        when(ticketMapper.selectComplaintById(1L)).thenReturn(issue);
        TicketMessage old = new TicketMessage();
        old.setId_wsh(99L);
        old.setLegacy_complaint_message_id_wsh(3L);
        when(ticketMessageMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(old));

        var service = service();
        var message = service.listMessages(1L, OWNER_ID, false).get(0);
        assertEquals(3L, message.getId_wsh());
        assertEquals(1L, message.getComplaint_id_wsh());
        var result = service.processForStaff(1L, "核实", "resolved", true);
        assertEquals(1L, result.getId_wsh());
        verify(ticketMapper).casUpdateStatus(eq(90L), anyString(), eq("resolved"), eq("核实"));
        verify(messageSender).sendComplaintProcess(1L);
    }

    @Test
    @DisplayName("订单投诉必须由订单主人发起")
    void orderComplaintRequiresOrderOwner() {
        when(orderMapper.selectByIdForUpdate(ORDER_ID)).thenReturn(order(ORDER_ID, STRANGER_ID));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().create(requestForOrder(), OWNER_ID));

        assertEquals(403, exception.getCode());
        verify(ticketMapper, never()).insert(any(Ticket.class));
    }

    @Test
    void orderDefinesServiceAndOnlyActiveAdminsReceiveTheComplaint() {
        var order = order(ORDER_ID, OWNER_ID);
        order.setKeeper_id_wsh(20L);
        order.setOrder_no_wsh("ORD100");
        when(orderMapper.selectByIdForUpdate(ORDER_ID)).thenReturn(order);
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order);
        when(recipients.findActiveUserIdsByRole("ADMIN")).thenReturn(List.of(ADMIN_ID));
        var result = service().create(requestForOrder(), OWNER_ID);
        verify(files).requireComplaintImages(OWNER_ID, "/minio/complaints/sample.png");
        assertEquals(MERCHANT_ID, result.getMerchant_id_wsh());
        assertEquals("service", result.getTarget_type_wsh());
        assertEquals(55L, result.getTarget_id_wsh());
        assertEquals("ORD100", result.getEvidence_summary_wsh().getOrder_no_wsh());
        var note = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(note.capture());
        assertEquals(ADMIN_ID, note.getValue().getUser_id_wsh());
    }

    @Test
    void onlyKeeperOnThisOrderIsEligible() {
        var order = order(ORDER_ID, OWNER_ID);
        when(orderMapper.selectByIdForUpdate(ORDER_ID)).thenReturn(order);
        var req = requestForOrder();
        req.setTarget_type_wsh("keeper");
        req.setTarget_id_wsh(20L);
        assertThrows(BusinessException.class, () -> service().create(req, OWNER_ID));
        order.setKeeper_id_wsh(21L);
        assertThrows(BusinessException.class, () -> service().create(req, OWNER_ID));
        order.setKeeper_id_wsh(20L);
        assertEquals(20L, service().create(req, OWNER_ID).getTarget_id_wsh());
    }

    @Test
    void orderTextPhotoAndSupportedTargetAreRequired() {
        var req = requestForOrder();
        req.setOrder_id_wsh(null);
        assertThrows(BusinessException.class, () -> service().create(req, OWNER_ID));
        when(orderMapper.selectByIdForUpdate(ORDER_ID)).thenReturn(order(ORDER_ID, OWNER_ID));
        req.setOrder_id_wsh(ORDER_ID);
        req.setContent_wsh("  ");
        assertThrows(BusinessException.class, () -> service().create(req, OWNER_ID));
        req.setContent_wsh("情况说明");
        req.setImages_wsh(" ");
        assertThrows(BusinessException.class, () -> service().create(req, OWNER_ID));
        req.setImages_wsh("/minio/complaints/sample.png");
        req.setTarget_type_wsh("merchant");
        assertThrows(BusinessException.class, () -> service().create(req, OWNER_ID));
        verify(ticketMapper, never()).insert(any(Ticket.class));
    }

    @Test
    @DisplayName("10 分钟内第 4 条投诉被限流（429）")
    void createIsRateLimited() {
        PetOrder order = order(ORDER_ID, OWNER_ID);
        order.setMerchant_id_wsh(MERCHANT_ID);
        when(orderMapper.selectByIdForUpdate(ORDER_ID)).thenReturn(order);
        // 第一条 selectCount 是 10 分钟内计数
        when(ticketMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(3L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().create(requestForOrder(), OWNER_ID));

        assertEquals(429, exception.getCode());
        verify(ticketMapper, never()).insert(any(Ticket.class));
    }

    @Test
    @DisplayName("同单同对象已有处理中的投诉时不允许重复提交")
    void createRejectsDuplicateInProgressComplaint() {
        PetOrder order = order(ORDER_ID, OWNER_ID);
        order.setMerchant_id_wsh(MERCHANT_ID);
        when(orderMapper.selectByIdForUpdate(ORDER_ID)).thenReturn(order);
        // 第一次返回 0（未限流），第二次返回 1（已存在处理中的投诉）
        when(ticketMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().create(requestForOrder(), OWNER_ID));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("重复提交"));
        verify(ticketMapper, never()).insert(any(Ticket.class));
    }

    @Test
    void staffWithoutAdminRoleCannotHandleOrInspectEvidence() {
        var service = service();
        assertThrows(BusinessException.class, () -> service.listPageForStaff(new TicketListRequestDTO(), false));
        assertThrows(BusinessException.class, () -> service.getEvidenceForStaff(1L, false));
        assertThrows(BusinessException.class, () -> service.processForStaff(1L, "结论", "resolved", false));
        assertThrows(BusinessException.class, () -> service.accept(1L, false));
        verify(ticketMapper, never()).selectComplaintById(any());
    }

    // ── 消息 ────────────────────────────────────────────────

    @Test
    @DisplayName("本人和管理员只读历史投诉留言")
    void ownerAndAdminCanReadHistory() {
        when(ticketMapper.selectComplaintById(1L)).thenReturn(merchantComplaint(MERCHANT_ID));
        when(ticketMessageMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        service().listMessages(1L, OWNER_ID, false);

        service().listMessages(1L, ADMIN_ID, true);
        verify(ticketMessageMapper, times(2)).selectList(any(LambdaQueryWrapper.class));
        org.mockito.Mockito.verifyNoMoreInteractions(ticketMessageMapper);
    }

    @Test
    @DisplayName("无关用户读取投诉消息被拒绝")
    void strangerCannotReadMessages() {
        when(ticketMapper.selectComplaintById(1L)).thenReturn(merchantComplaint(MERCHANT_ID));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().listMessages(1L, STRANGER_ID, false));

        assertEquals(403, exception.getCode());
        org.mockito.Mockito.verifyNoInteractions(ticketMessageMapper);
    }

    // ── 证据 ────────────────────────────────────────────────

    @Test
    @DisplayName("证据包包含订单摘要、聊天记录与护理记录")
    void evidenceIncludesRecentChatAndCareRecords() {
        Ticket complaint = new Ticket();
        complaint.setKind_wsh("complaint");
        complaint.setId_wsh(1L);
        complaint.setOrder_id_wsh(ORDER_ID);
        complaint.setUser_id_wsh(OWNER_ID);
        complaint.setTitle_wsh("Service issue");
        complaint.setContent_wsh("Need customer service review");

        PetOrder order = order(ORDER_ID, OWNER_ID);
        order.setOrder_no_wsh("ORD100");
        order.setStatus_wsh("in_progress");

        ChatMessage message = new ChatMessage();
        message.setId_wsh(11L);
        message.setOrder_id_wsh(ORDER_ID);
        message.setContent_wsh("Please check this");
        CareRecord record = new CareRecord();
        record.setId_wsh(21L);
        record.setOrder_id_wsh(ORDER_ID);
        record.setContent_wsh("Lunch photo");

        when(ticketMapper.selectComplaintById(1L)).thenReturn(complaint);
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order);
        when(chatMessageMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        when(careRecordMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        when(chatMessageMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(message));
        when(careRecordMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(record));

        ComplaintEvidenceDTO evidence = service().getEvidenceForStaff(1L, true);

        assertEquals("ORD100", evidence.getSummary_wsh().getOrder_no_wsh());
        assertEquals(1, evidence.getChat_messages_wsh().size());
        assertEquals("Please check this", evidence.getChat_messages_wsh().get(0).getContent_wsh());
        assertEquals(1, evidence.getCare_records_wsh().size());
        assertEquals("Lunch photo", evidence.getCare_records_wsh().get(0).getContent_wsh());
    }

    // ── D1 状态守卫 ─────────────────────────────────────────

    @Test
    @DisplayName("D1：已处理的投诉不能再被驳回")
    void resolvedComplaintCannotBeRejected() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        complaint.setStatus_wsh("resolved");
        complaint.setResult_wsh("已退款");
        when(ticketMapper.selectComplaintById(1L)).thenReturn(complaint);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().processForStaff(1L, "改判驳回", "rejected", true));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("已处理完成"));
        verify(ticketMapper, never()).casUpdateStatus(anyLong(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("D1：已驳回的投诉不能再被处理完成")
    void rejectedComplaintCannotBeResolved() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        complaint.setStatus_wsh("rejected");
        complaint.setResult_wsh("证据不足");
        when(ticketMapper.selectComplaintById(1L)).thenReturn(complaint);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().processForStaff(1L, "改判通过", "resolved", true));

        assertEquals(400, exception.getCode());
        verify(ticketMapper, never()).casUpdateStatus(anyLong(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("D1：重复提交相同结论按幂等返回，不写库、不发 MQ")
    void repeatedResolveWithSameResultIsIdempotent() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        complaint.setStatus_wsh("resolved");
        complaint.setResult_wsh("已退款");
        when(ticketMapper.selectComplaintById(1L)).thenReturn(complaint);

        ComplaintDTO result = service().processForStaff(1L, "已退款", "resolved", true);

        assertEquals("resolved", result.getStatus_wsh());
        assertEquals("已退款", result.getResult_wsh());
        verify(ticketMapper, never()).casUpdateStatus(anyLong(), anyString(), anyString(), any());
        verify(messageSender, never()).sendComplaintProcess(any());
    }

    @Test
    @DisplayName("D1：终态下用不同结论覆盖被拒绝")
    void terminalStateCannotBeOverwrittenWithDifferentResult() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        complaint.setStatus_wsh("resolved");
        complaint.setResult_wsh("已退款");
        when(ticketMapper.selectComplaintById(1L)).thenReturn(complaint);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().processForStaff(1L, "改判成别的原因", "resolved", true));

        assertEquals(400, exception.getCode());
        verify(ticketMapper, never()).casUpdateStatus(anyLong(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("D1：并发下 CAS 失败但结果一致，按幂等返回成功")
    void concurrentSameResultIsIdempotent() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        when(ticketMapper.selectComplaintById(1L))
                .thenReturn(complaint)                                    // 首次读取
                .thenReturn(merchantComplaintWith(MERCHANT_ID, "resolved", "已退款")); // CAS 失败后重读
        when(ticketMapper.casUpdateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(0);

        ComplaintDTO result = service().processForStaff(1L, "已退款", "resolved", true);

        assertEquals("resolved", result.getStatus_wsh());
        verify(messageSender, never()).sendComplaintProcess(any());
    }

    @Test
    @DisplayName("D1：并发下 CAS 失败且结果不同，要求刷新")
    void concurrentDifferentResultAsksForRefresh() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        when(ticketMapper.selectComplaintById(1L))
                .thenReturn(complaint)
                .thenReturn(merchantComplaintWith(MERCHANT_ID, "rejected", "证据不足"));
        when(ticketMapper.casUpdateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().processForStaff(1L, "已退款", "resolved", true));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("状态已变化"));
    }

    @Test
    @DisplayName("D1：非法状态值（未知状态）不允许处理")
    void unknownCurrentStatusIsRejected() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        complaint.setStatus_wsh("archived");
        when(ticketMapper.selectComplaintById(1L)).thenReturn(complaint);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().processForStaff(1L, "x", "resolved", true));

        assertEquals(400, exception.getCode());
    }

    // ── D2 通知只发一次 ─────────────────────────────────────

    @Test
    @DisplayName("D2：处理投诉不再同步发站内通知，统一交给 MQ 消费方")
    void resolveDoesNotCreateSyncNotification() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        when(ticketMapper.selectComplaintById(1L)).thenReturn(complaint);

        service().processForStaff(1L, "已退款", "resolved", true);

        verify(notificationService, never()).create(any());
        verify(messageSender, times(1)).sendComplaintProcess(1L);
    }

    @Test
    @DisplayName("受理投诉仍然发一条受理通知，并把状态推到 processing")
    void acceptMovesToProcessingAndNotifies() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        when(ticketMapper.selectComplaintById(1L)).thenReturn(complaint);

        ComplaintDTO result = service().accept(1L, true);

        assertEquals("processing", result.getStatus_wsh());
        assertEquals("processing", complaint.getStatus_wsh());
        verify(ticketMapper).casUpdateStatus(anyLong(), anyString(), anyString(), any());
        verify(notificationService, times(1)).create(any());
    }

    @Test
    @DisplayName("并发受理时 CAS 失败，返回「仅待处理可受理」")
    void concurrentAcceptFailsWhenStatusChanged() {
        Ticket complaint = merchantComplaint(MERCHANT_ID);
        when(ticketMapper.selectComplaintById(1L)).thenReturn(complaint);
        when(ticketMapper.casUpdateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().accept(1L, true));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("仅待处理"));
        verify(notificationService, never()).create(any());
    }

    // ── 工具 ────────────────────────────────────────────────

    private ComplaintServiceImpl service() {
        return new ComplaintServiceImpl(
                ticketMapper,
                ticketMessageMapper,
                userMapper,
                notificationService,
                orderMapper,
                chatMessageMapper,
                careRecordMapper,
                merchantMapper,
                keeperMapper,
                serviceItemMapper,
                petMapper,
                messageSender, recipients, files);
    }

    private ComplaintCreateRequestDTO requestForOrder() {
        ComplaintCreateRequestDTO request = new ComplaintCreateRequestDTO();
        request.setOrder_id_wsh(ORDER_ID);
        request.setTarget_type_wsh("service");
        request.setImages_wsh("/minio/complaints/sample.png");
        request.setContent_wsh("Need customer service review");
        return request;
    }

    private PetOrder order(Long orderId, Long ownerId) {
        PetOrder order = new PetOrder();
        order.setId_wsh(orderId);
        order.setOwner_id_wsh(ownerId);
        order.setService_id_wsh(55L);
        order.setMerchant_id_wsh(MERCHANT_ID);
        return order;
    }

    private Ticket merchantComplaint(Long merchantId) {
        return merchantComplaintWith(merchantId, "pending", null);
    }

    private Ticket merchantComplaintWith(Long merchantId, String status, String result) {
        Ticket complaint = new Ticket();
        complaint.setKind_wsh("complaint");
        complaint.setId_wsh(1L);
        complaint.setMerchant_id_wsh(merchantId);
        complaint.setUser_id_wsh(OWNER_ID);
        complaint.setTitle_wsh("Service issue");
        complaint.setContent_wsh("Need customer service review");
        complaint.setStatus_wsh(status);
        complaint.setResult_wsh(result);
        return complaint;
    }
}
