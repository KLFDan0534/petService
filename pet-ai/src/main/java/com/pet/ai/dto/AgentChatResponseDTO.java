package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 智能体对话响应体。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AgentChatResponseDTO {

    @Schema(description = "模型最终回复")
    private String reply_wsh;

    @Schema(description = "会话ID，下一轮带上它即可延续上下文")
    private String session_id_wsh;
}
