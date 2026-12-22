package com.pet.ai.service;

import com.pet.ai.dto.AiHandoffRequestDTO;
import com.pet.ai.entity.AiChatHistory;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.BusinessException;
import com.pet.common.StatusCode;
import com.pet.customer.dto.ChatAgentAssignDTO;
import com.pet.customer.service.ChatService;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiHandoffServiceTest {

    @Mock private AiChatHistoryService historyService;
    @Mock private ChatService chatService;
    @Mock private MerchantMapper merchantMapper;

    private AiHandoffService service;

    @BeforeEach
    void setUp() {
        service = new AiHandoffService(historyService, chatService, merchantMapper);
    }

    @Test
    void handoff_loadsCurrentUsersCurrentSessionAndPassesVerbatimContext() {
        when(merchantMapper.selectById(30L)).thenReturn(merchant(30L, StatusCode.MERCHANT_APPROVED.getValue()));
        when(historyService.getSessionMessages(10L, "session-a")).thenReturn(List.of(
                message("user", "我的订单什么时候退款？"),
                message("assistant", "退款以商家审核为准。"),
                message("assistant", "   ")));
        ChatAgentAssignDTO expected = new ChatAgentAssignDTO();
        expected.setUser_id_wsh(40L);
        when(chatService.handoffFromAi(eq(10L), eq(30L), any())).thenReturn(expected);

        AiHandoffRequestDTO request = request("session-a", 30L);
        ChatAgentAssignDTO result = service.handoff(10L, request);

        assertEquals(40L, result.getUser_id_wsh());
        verify(historyService).getSessionMessages(10L, "session-a");
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> captor = ArgumentCaptor.forClass(List.class);
        verify(chatService).handoffFromAi(eq(10L), eq(30L), captor.capture());
        assertEquals(List.of("用户：我的订单什么时候退款？", "AI：退款以商家审核为准。"), captor.getValue());
    }

    @Test
    void handoff_rejectsMissingMerchantBeforeReadingHistory() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.handoff(10L, request("session-a", null)));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("商家"));
        verify(historyService, never()).getSessionMessages(anyLong(), any());
        verify(chatService, never()).handoffFromAi(anyLong(), anyLong(), any());
    }

    @Test
    void handoff_rejectsMissingOrBlankSession() {
        BusinessException nullSession = assertThrows(BusinessException.class,
                () -> service.handoff(10L, request(null, 30L)));
        BusinessException blankSession = assertThrows(BusinessException.class,
                () -> service.handoff(10L, request("  ", 30L)));

        assertEquals(400, nullSession.getCode());
        assertEquals(400, blankSession.getCode());
        verify(historyService, never()).getSessionMessages(anyLong(), any());
    }

    @Test
    void handoff_rejectsUnknownMerchant() {
        when(merchantMapper.selectById(30L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.handoff(10L, request("session-a", 30L)));

        assertEquals(404, exception.getCode());
        verify(historyService, never()).getSessionMessages(anyLong(), any());
    }

    @Test
    void handoff_rejectsUnapprovedMerchant() {
        when(merchantMapper.selectById(30L)).thenReturn(merchant(30L, StatusCode.MERCHANT_PENDING.getValue()));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.handoff(10L, request("session-a", 30L)));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("不可咨询"));
        verify(historyService, never()).getSessionMessages(anyLong(), any());
        verify(chatService, never()).handoffFromAi(anyLong(), anyLong(), any());
    }

    @Test
    void handoff_rejectsWhenCurrentUserHasNoMessagesInSession() {
        when(merchantMapper.selectById(30L)).thenReturn(merchant(30L, StatusCode.MERCHANT_APPROVED.getValue()));
        when(historyService.getSessionMessages(10L, "other-users-session")).thenReturn(List.of());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.handoff(10L, request("other-users-session", 30L)));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("没有可转接"));
        verify(chatService, never()).handoffFromAi(anyLong(), anyLong(), any());
    }

    private AiHandoffRequestDTO request(String sessionId, Long merchantId) {
        AiHandoffRequestDTO request = new AiHandoffRequestDTO();
        request.setSession_id_wsh(sessionId);
        request.setMerchant_id_wsh(merchantId);
        return request;
    }

    private AiChatHistory message(String role, String content) {
        AiChatHistory history = new AiChatHistory();
        history.setRole_wsh(role);
        history.setContent_wsh(content);
        return history;
    }

    private Merchant merchant(Long id, Integer status) {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(id);
        merchant.setStatus_wsh(status);
        return merchant;
    }
}
