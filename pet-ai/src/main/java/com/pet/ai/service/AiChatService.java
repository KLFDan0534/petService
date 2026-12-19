package com.pet.ai.service;

import com.pet.ai.dto.AiChatRequestDTO;
import com.pet.ai.dto.AiChatResponseDTO;

/** 智能客服先由模型选择 Skill，再按对应说明回答并判断是否需要人工协助。 */
public interface AiChatService {

    /** 校验消息、执行 Skill、保存对话并返回回复和转人工标记。 */
    AiChatResponseDTO chat(AiChatRequestDTO request, Long userId);
}
