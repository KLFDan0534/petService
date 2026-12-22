package com.pet.customer.service;

import com.pet.common.BusinessException;
import com.pet.common.StatusCode;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.customer.dto.ChatAgentAssignDTO;
import com.pet.customer.dto.ChatMessageDTO;
import com.pet.customer.entity.ChatMessage;
import com.pet.customer.mapper.ChatMessageMapper;
import com.pet.customer.service.impl.ChatServiceImpl;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import com.pet.system.mapper.UserRoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceHandoffTest {

    @Mock private ChatMessageMapper chatMessageMapper;
    @Mock private UserRoleMapper userRoleMapper;
    @Mock private UserMapper userMapper;
    @Mock private MerchantCustomerServiceService merchantCustomerServiceService;
    @Mock private ChatEventBroadcaster chatEventBroadcaster;
    @Mock private NotificationService notificationService;
    @Mock private MerchantMapper merchantMapper;

    private ChatServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ChatServiceImpl(chatMessageMapper, userRoleMapper, userMapper,
                merchantCustomerServiceService, chatEventBroadcaster, notificationService, merchantMapper);
    }

    @Test
    void assignCustomerServiceAgent_onlyPicksOnlineAgentAffiliatedWithApprovedMerchant() {
        when(userRoleMapper.selectActiveUserIdsByRoleCode("CUSTOMER_SERVICE"))
                .thenReturn(List.of(10L, 40L, 41L, 42L));
        when(merchantCustomerServiceService.getApprovedMerchantIds(40L)).thenReturn(Set.of());
        when(merchantCustomerServiceService.getApprovedMerchantIds(41L)).thenReturn(Set.of(31L));
        when(merchantMapper.selectBatchIds(Set.of(31L))).thenReturn(List.of(merchant(31L, StatusCode.MERCHANT_PENDING.getValue())));
        when(merchantCustomerServiceService.getApprovedMerchantIds(42L)).thenReturn(Set.of(32L));
        when(merchantMapper.selectBatchIds(Set.of(32L))).thenReturn(List.of(merchant(32L, StatusCode.MERCHANT_APPROVED.getValue())));
        when(chatEventBroadcaster.isOnline(42L)).thenReturn(true);
        when(userMapper.selectById(42L)).thenReturn(user(42L, "客服丁"));

        ChatAgentAssignDTO result = service.assignCustomerServiceAgent(10L);

        assertEquals(42L, result.getUser_id_wsh());
        assertEquals("客服丁", result.getName_wsh());
    }

    @Test
    void assignCustomerServiceAgent_rejectsWhenOnlyUnaffiliatedOrOfflineAgentsExist() {
        when(userRoleMapper.selectActiveUserIdsByRoleCode("CUSTOMER_SERVICE")).thenReturn(List.of(40L, 41L));
        when(merchantCustomerServiceService.getApprovedMerchantIds(40L)).thenReturn(Set.of());
        when(merchantCustomerServiceService.getApprovedMerchantIds(41L)).thenReturn(Set.of(30L));
        when(merchantMapper.selectBatchIds(Set.of(30L)))
                .thenReturn(List.of(merchant(30L, StatusCode.MERCHANT_APPROVED.getValue())));
        when(chatEventBroadcaster.isOnline(41L)).thenReturn(false);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.assignCustomerServiceAgent(10L));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("在线客服"));
    }

    @Test
    void handoffFromAi_onlyPicksAuthorizedOnlineAgentForMerchantAndCarriesContext() {
        when(merchantCustomerServiceService.getApprovedCsUserIds(30L)).thenReturn(Set.of(40L, 41L, 42L));
        when(chatEventBroadcaster.isOnline(40L)).thenReturn(true);
        when(chatEventBroadcaster.isOnline(41L)).thenReturn(false);
        when(chatEventBroadcaster.isOnline(42L)).thenReturn(false);
        when(userMapper.selectById(40L)).thenReturn(user(40L, "客服甲"));
        doAnswer(invocation -> {
            ((ChatMessage) invocation.getArgument(0)).setId_wsh(100L);
            return 1;
        }).when(chatMessageMapper).insert(any(ChatMessage.class));

        ChatAgentAssignDTO result = service.handoffFromAi(10L, 30L,
                List.of("用户：我的订单什么时候退款？", "AI：退款以商家审核为准。"));

        assertEquals(40L, result.getUser_id_wsh());
        assertEquals("客服甲", result.getName_wsh());
        ArgumentCaptor<ChatMessage> captor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageMapper).insert(captor.capture());
        ChatMessage saved = captor.getValue();
        assertEquals(10L, saved.getFrom_user_id_wsh());
        assertEquals(40L, saved.getTo_user_id_wsh());
        assertTrue(saved.getContent_wsh().contains("用户：我的订单什么时候退款？"));
        assertTrue(saved.getContent_wsh().contains("AI：退款以商家审核为准。"));
        verify(chatEventBroadcaster).broadcastMessage(any(ChatMessageDTO.class));
        ArgumentCaptor<Notification> notificationCaptor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(notificationCaptor.capture());
        assertEquals(40L, notificationCaptor.getValue().getUser_id_wsh());
        assertEquals("chat", notificationCaptor.getValue().getType_wsh());
    }

    @Test
    void handoffFromAi_rejectsWhenNoOnlineAuthorizedAgent() {
        when(merchantCustomerServiceService.getApprovedCsUserIds(30L)).thenReturn(Set.of(41L));
        when(chatEventBroadcaster.isOnline(41L)).thenReturn(false);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.handoffFromAi(10L, 30L, List.of("用户：你好")));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("没有在线客服"));
        verify(chatMessageMapper, never()).insert(any(ChatMessage.class));
        verify(notificationService, never()).create(any(Notification.class));
    }

    @Test
    void handoffFromAi_rejectsMissingMerchantContext() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.handoffFromAi(10L, null, List.of("用户：你好")));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("选择"));
        verify(chatMessageMapper, never()).insert(any(ChatMessage.class));
    }

    @Test
    void handoffFromAi_neverPicksCurrentUserEvenIfAuthorizedAndOnline() {
        when(merchantCustomerServiceService.getApprovedCsUserIds(30L)).thenReturn(Set.of(10L, 40L));
        when(chatEventBroadcaster.isOnline(40L)).thenReturn(true);
        when(userMapper.selectById(40L)).thenReturn(user(40L, "客服乙"));

        ChatAgentAssignDTO result = service.handoffFromAi(10L, 30L, List.of("用户：你好"));

        assertEquals(40L, result.getUser_id_wsh());
    }

    @Test
    void handoffFromAi_preservesLongContextBySplittingWithoutLosingText() {
        when(merchantCustomerServiceService.getApprovedCsUserIds(30L)).thenReturn(Set.of(40L));
        when(chatEventBroadcaster.isOnline(40L)).thenReturn(true);
        when(userMapper.selectById(40L)).thenReturn(user(40L, "客服丙"));
        String longLine = "用户：" + "文".repeat(1999 - "【AI 对话记录】\n用户：".length()) + "🐾" + "很长的原文".repeat(200);

        service.handoffFromAi(10L, 30L, List.of(longLine));

        ArgumentCaptor<ChatMessage> captor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageMapper, times(2)).insert(captor.capture());
        List<String> chunks = new ArrayList<>();
        for (ChatMessage message : captor.getAllValues()) {
            assertTrue(message.getContent_wsh().length() <= 2000);
            assertTrue(java.nio.charset.StandardCharsets.UTF_8.newEncoder().canEncode(message.getContent_wsh()));
            chunks.add(message.getContent_wsh());
        }
        assertEquals("【AI 对话记录】\n" + longLine, String.join("", chunks));
    }

    private User user(Long id, String nickname) {
        User user = new User();
        user.setId_wsh(id);
        user.setNickname_wsh(nickname);
        return user;
    }

    private Merchant merchant(Long id, Integer status) {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(id);
        merchant.setStatus_wsh(status);
        return merchant;
    }
}
