package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * AI 客服对话请求体（{@code POST /api/ai/chat}）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO；服务端私有 ObjectMapper（ChromaService 解析向量结果、
 * AgentSessionStoreImpl 读写 state_json）与 HTTP 请求绑定隔离，不适用于本请求体。
 */
@Data
public class AiChatRequestDTO {

    /**
     * 用途：用户本轮消息。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + 长度上限（调用方带 {@code @Valid}，注解生效）；
     * 合法值：非空且在长度上限内（上限值待确认）；约束：非空注解 + Service 长度校验；
     * 非法处理：空 → 400（E1），超长 → Service 400（:90）。
     */
    @Schema(description = "用户消息")
    @NotBlank(message = "消息不能为空")
    private String message_wsh;

    /**
     * 用途：前端会话ID，用于关联历史记录，可空（服务端生成）。
     * 来源：客户端 JSON；必填性：FREE（无注解且 Service 未见校验）；合法值：无校验（待确认）；
     * 约束：无；非法处理：原样使用/落库（STORED）。
     */
    @Schema(description = "会话ID（可选，前端传入以关联历史记录）")
    private String session_id_wsh;

    /**
     * 用途：随请求携带的历史对话，最多使用最近 10 条。
     * 来源：客户端 JSON；必填性：SOFT（可选）；合法值：元素为 {@link ChatTurn}；约束：仅取最近 10 条；
     * 非法处理：超长截断（:214-215），元素 role 未知按 {@code user} 处理（:220）。
     */
    @Schema(description = "历史对话（可选，最多携带最近10条）")
    private List<ChatTurn> history_wsh;

    /**
     * 历史对话中的一条消息。
     * <p>
     * 两个字段均无校验注解；role 合法值为 user/assistant，但无白名单，未知值按 user 处理。
     */
    @Data
    public static class ChatTurn {
        /** 角色。来源：客户端 JSON；必填性：FREE（无注解）；合法值：user / assistant（无白名单）；非法处理：未知值按 user 处理（STORED 为 user）。 */
        @Schema(description = "角色: user/assistant")
        private String role;
        /** 消息内容。来源：客户端 JSON；必填性：FREE（无注解）；合法值：无校验（待确认）；约束：无；非法处理：原样使用/落库（STORED）。 */
        @Schema(description = "消息内容")
        private String content;
    }
}
