package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * AI 客服对话响应体（非请求绑定）。
 * <p>
 * 全部字段由服务端生成/派生（AUTO，AiChatServiceImpl.java:110-152），其中 {@code need_human_wsh} 由服务端判定；
 * 必填性、合法值、约束不适用，客户端传值被 IGNORED，不影响响应。
 */
@Data
public class AiChatResponseDTO {
    /** AI 回复内容。来源：服务端生成（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "AI 回复内容")
    private String reply_wsh;

    /** 是否需要转人工服务。来源：服务端判定（AUTO）；合法值：true/false；客户端传值 IGNORED。 */
    @Schema(description = "是否需要转人工服务")
    private boolean need_human_wsh;

    /** 命中的知识库文档标题。来源：服务端检索结果（AUTO，ChromaService 私有 ObjectMapper 解析）；客户端传值 IGNORED。 */
    @Schema(description = "命中的知识库文档标题")
    private List<String> sources_wsh;

    /** 会话ID。来源：服务端生成（AUTO），前端用于关联历史记录；客户端传值 IGNORED。 */
    @Schema(description = "会话ID（前端用于关联历史记录）")
    private String session_id_wsh;
}
