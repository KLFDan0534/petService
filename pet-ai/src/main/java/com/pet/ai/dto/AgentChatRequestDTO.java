package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 智能体对话请求体（POST /api/agent/chat）。
 */
@Data
public class AgentChatRequestDTO {

    @Schema(description = "用户消息")
    @NotBlank(message = "消息不能为空")
    @Size(max = 500, message = "消息不能超过500字")
    private String message_wsh;

    @Schema(description = "会话ID（可选，首次不传由服务端生成）")
    private String session_id_wsh;
}
