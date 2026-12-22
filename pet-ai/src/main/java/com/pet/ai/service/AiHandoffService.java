package com.pet.ai.service;

import com.pet.ai.dto.AiHandoffRequestDTO;
import com.pet.ai.entity.AiChatHistory;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.BusinessException;
import com.pet.common.StatusCode;
import com.pet.customer.dto.ChatAgentAssignDTO;
import com.pet.customer.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 对话转人工：只读取当前用户当前会话的原文，并交给聊天服务按商家分配在线客服。
 */
@Service
@RequiredArgsConstructor
public class AiHandoffService {

    private final AiChatHistoryService historyService;
    private final ChatService chatService;
    private final MerchantMapper merchantMapper;

    public ChatAgentAssignDTO handoff(Long userId, AiHandoffRequestDTO request) {
        if (userId == null) {
            throw new BusinessException(401, "login required");
        }
        if (request == null || request.getSession_id_wsh() == null || request.getSession_id_wsh().isBlank()) {
            throw new BusinessException(400, "当前没有可转接的AI对话");
        }
        if (request.getMerchant_id_wsh() == null) {
            throw new BusinessException(400, "请先选择要咨询的商家");
        }
        Merchant merchant = merchantMapper.selectById(request.getMerchant_id_wsh());
        if (merchant == null) {
            throw new BusinessException(404, "商家不存在");
        }
        if (merchant.getStatus_wsh() == null
                || !Integer.valueOf(StatusCode.MERCHANT_APPROVED.getValue()).equals(merchant.getStatus_wsh())) {
            throw new BusinessException(400, "该商家暂不可咨询");
        }
        List<AiChatHistory> messages = historyService.getSessionMessages(userId, request.getSession_id_wsh());
        if (messages == null || messages.isEmpty()) {
            throw new BusinessException(400, "当前没有可转接的AI对话");
        }
        List<String> contextLines = new ArrayList<>();
        for (AiChatHistory message : messages) {
            if (message == null || message.getContent_wsh() == null || message.getContent_wsh().isBlank()) {
                continue;
            }
            String role = "assistant".equals(message.getRole_wsh()) ? "AI" : "用户";
            contextLines.add(role + "：" + message.getContent_wsh());
        }
        if (contextLines.isEmpty()) {
            throw new BusinessException(400, "当前没有可转接的AI对话");
        }
        return chatService.handoffFromAi(userId, request.getMerchant_id_wsh(), contextLines);
    }
}
