package com.pet.customer.controller;

import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.StatusCode;
import com.pet.customer.dto.CsConversationDTO;
import com.pet.customer.mapper.ChatMessageMapper;
import com.pet.customer.service.ChatEventBroadcaster;
import com.pet.customer.service.MerchantCustomerServiceService;
import com.pet.customer.service.impl.ChatServiceImpl;
import com.pet.security.JwtAuthenticationToken;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ChatControllerTest {
    @Mock private ChatMessageMapper mapper;
    @Mock private MerchantCustomerServiceService support;
    @Mock private MerchantMapper merchants;
    @Mock private UserMapper users;
    @Mock private ChatEventBroadcaster events;
    @InjectMocks private ChatServiceImpl chatService;

    @Test
    void assigningAnAgentLeavesPastConversationsUntouched() {
        var merchant = new Merchant();
        merchant.setStatus_wsh(StatusCode.MERCHANT_APPROVED.getValue());
        var agent = new User();
        agent.setId_wsh(50L);
        when(merchants.selectById(3L)).thenReturn(merchant);
        when(support.getApprovedCsUserIds(3L)).thenReturn(Set.of(50L));
        when(users.selectById(50L)).thenReturn(agent);
        assertEquals(50L, chatService.contactMerchantCs(10L, 3L).getUser_id_wsh());
        verifyNoInteractions(mapper);
    }

    @Test
    void personalConversationsUseOnlyAuthenticatedUserAndRoles() throws Exception {
        var token = new JwtAuthenticationToken(31L, "merchant", List.of(new SimpleGrantedAuthority("ROLE_MERCHANT")));
        var chat = new CsConversationDTO();
        chat.setOther_user_id_wsh(10L);
        when(mapper.selectConversations(31L, false)).thenReturn(List.of(chat));
        var mvc = MockMvcBuilders.standaloneSetup(new ChatController(chatService, null, null))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        SecurityContextHolder.getContext().setAuthentication(token);
        try {
            mvc.perform(get("/api/chat/conversations").param("userId", "99").param("admin", "true"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data[0].other_user_id_wsh").value(10));
            verify(mapper).selectConversations(31L, false);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
