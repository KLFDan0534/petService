package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 知识库问答请求体（{@code POST /api/rag/ask}）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO；服务端私有 ObjectMapper（ChromaService 解析向量结果）
 * 与 HTTP 请求绑定隔离，不适用于本请求体。
 */
@Data
public class RagAskRequestDTO {
    /**
     * 用途：用户问题，用于知识库检索与 AI 回答。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank}（调用方带 {@code @Valid}，注解生效）；
     * 合法值：trim 后非空白；约束：非空注解；非法处理：空 → 400（E1）。
     */
    @Schema(description = "用户问题")
    @NotBlank(message = "问题不能为空")
    private String question_wsh;
}
