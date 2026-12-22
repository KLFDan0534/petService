package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * AI 对话转人工请求。
 */
@Data
public class AiHandoffRequestDTO {

    @Schema(description = "当前 AI 会话ID")
    private String session_id_wsh;

    @Schema(description = "当前相关商家ID")
    private Long merchant_id_wsh;
}
