package com.pet.admin;

import com.pet.ai.dto.AiReportCreateRequestDTO;
import com.pet.ai.entity.AiReport;
import com.pet.ai.mapper.AiReportMapper;
import com.pet.ai.service.AiReportService;
import com.pet.ai.service.impl.AiReportServiceImpl;
import com.pet.ai.service.impl.LlmChatServiceImpl;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.pet.mapper.CareRecordMapper;
import com.pet.pet.mapper.PetMapper;
import com.pet.system.mapper.RoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AI 报告 · metadata 检索契约")
class AiReportServiceTest {

    private static final Long USER_ID = 7L;
    private static final Long ORDER_ID = 100L;

    @Mock private PetMapper petMapper;
    @Mock private KeeperMapper keeperMapper;
    @Mock private MerchantMapper merchantMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private CareRecordMapper careRecordMapper;
    @Mock private LlmChatServiceImpl aiChatService;
    @Mock private AiReportMapper aiReportMapper;
    @Mock private RoleMapper roleMapper;

    private AiReportService service;

    @BeforeEach
    void setUp() {
        service = new AiReportServiceImpl(petMapper, keeperMapper, merchantMapper,
                orderMapper, careRecordMapper, aiChatService, aiReportMapper, roleMapper);
    }

    @Test
    @DisplayName("按订单返回 MySQL 中的报告")
    void returnsReportsByOrder() {
        stubOwnerAccess();
        AiReport stored = report(1L, "数据库里的报告");
        when(aiReportMapper.selectList(any())).thenReturn(List.of(stored));

        List<AiReport> result = service.getReportsByOrder(USER_ID, ORDER_ID);

        assertEquals(1, result.size());
        assertEquals("数据库里的报告", result.get(0).getContent_wsh());
    }

    @Test
    @DisplayName("订单没有报告时返回空列表")
    void returnsEmptyListWhenOrderHasNoReports() {
        stubOwnerAccess();
        when(aiReportMapper.selectList(any())).thenReturn(List.of());

        assertTrue(service.getReportsByOrder(USER_ID, ORDER_ID).isEmpty());
    }

    @Test
    @DisplayName("手工报告写入 MySQL")
    void storesManualReport() {
        when(roleMapper.selectRoleCodesByUserId(USER_ID)).thenReturn(List.of("ADMIN"));

        AiReportCreateRequestDTO request = new AiReportCreateRequestDTO();
        request.setOrder_id_wsh(ORDER_ID);
        request.setPet_id_wsh(11L);
        request.setKeeper_id_wsh(31L);
        request.setContent_wsh("手工录入的报告");
        request.setType_wsh("boarding");

        service.createReport(USER_ID, request);

        ArgumentCaptor<AiReport> reportCaptor = ArgumentCaptor.forClass(AiReport.class);
        verify(aiReportMapper).insert(reportCaptor.capture());
        AiReport stored = reportCaptor.getValue();
        assertEquals(ORDER_ID, stored.getOrder_id_wsh());
        assertEquals("手工录入的报告", stored.getContent_wsh());
        assertNotNull(stored.getCreated_at_wsh());
        verifyNoInteractions(aiChatService);
    }

    // ── 工具 ────────────────────────────────────────────────

    /** 让 requireOrderAccess 走「宠物主本人」分支：订单 owner 就是当前用户。 */
    private void stubOwnerAccess() {
        when(roleMapper.selectRoleCodesByUserId(USER_ID)).thenReturn(List.of());
        PetOrder order = new PetOrder();
        order.setId_wsh(ORDER_ID);
        order.setOrder_no_wsh("ORD-1");
        order.setOwner_id_wsh(USER_ID);
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order);
    }

    private AiReport report(Long id, String content) {
        AiReport report = new AiReport();
        report.setId_wsh(id);
        report.setOrder_id_wsh(ORDER_ID);
        report.setPet_id_wsh(11L);
        report.setKeeper_id_wsh(31L);
        report.setContent_wsh(content);
        report.setType_wsh("boarding");
        report.setCreated_at_wsh(LocalDateTime.of(2026, 11, 1, 10, 0));
        return report;
    }
}
