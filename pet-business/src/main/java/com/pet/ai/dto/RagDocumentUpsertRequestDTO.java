package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 知识库文档新增/编辑请求体（管理员端点）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO；服务端私有 ObjectMapper（ChromaService 解析向量结果）
 * 与 HTTP 请求绑定隔离，不适用于本请求体。
 * 映射：Service 逐字段 set 并重建向量；{@code category_wsh}/{@code source_type_wsh} 无白名单，
 * 任意字符串 trim 后原样 STORED（与有白名单的状态字段不同）。
 */
@Data
public class RagDocumentUpsertRequestDTO {
    /**
     * 用途：文档标题。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code ≤MAX_TITLE_LENGTH}（调用方带 {@code @Valid}，注解生效）
     * + Service 二次校验；合法值：非空且不超过最大标题长度（上限值待确认）；约束：非空 + 长度校验；
     * 非法处理：空/超长 → 400（:257,263）。
     */
    @Schema(description = "文档标题")
    @NotBlank(message = "文档标题不能为空")
    private String title_wsh;

    /**
     * 用途：文档内容（用于切分与重建向量）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code ≤MAX_CONTENT_LENGTH}（调用方带 {@code @Valid}，注解生效）
     * + Service 二次校验；合法值：非空且不超过最大内容长度（上限值待确认）；约束：非空 + 长度校验；
     * 非法处理：空/超长 → 400（:260,266）。
     */
    @Schema(description = "文档内容")
    @NotBlank(message = "文档内容不能为空")
    private String content_wsh;

    /**
     * 用途：文档分类。
     * 来源：客户端 JSON；必填性：FREE（无注解，端点虽有 {@code @Valid} 但无可校验注解）；
     * 合法值：文档声明为 boarding/refund/complaint/care/vaccine/agreement/rule，但无白名单校验（完整集合待确认）；
     * 约束：无；非法处理：任意字符串 trim 后原样 STORED，不拒绝。
     */
    @Schema(description = "分类: boarding/refund/complaint/care/vaccine/agreement/rule")
    private String category_wsh;

    /**
     * 用途：来源类型。
     * 来源：客户端 JSON；必填性：FREE（无注解）；合法值：无白名单（待确认）；
     * 约束：无；非法处理：任意字符串 trim 后原样 STORED，不拒绝。
     */
    @Schema(description = "来源类型")
    private String source_type_wsh;
}
