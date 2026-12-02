package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 举报内容请求，提交举报目标、类型与原因。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class ContentReviewReportRequestDTO {
    /**
     * 用途：举报目标类型（无白名单）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：@NotBlank；无白名单校验；注解：非空（trim 后非空白）。
     * 约束：白名单：见合法值。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java:77-87
     * 非法处理：空 → 400；未知值原样入库（拒绝）。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java:77-87。
     */
    @Schema(description = "目标类型")
    @NotBlank(message = "目标类型不能为空")
    private String target_type_wsh;

    /**
     * 用途：目标ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull；注解：非 null。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java:77-87
     * 非法处理：缺 → 400（E1）（拒绝）。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java:77-87。
     */
    @Schema(description = "目标ID")
    @NotNull(message = "目标ID不能为空")
    private Long target_id_wsh;

    /**
     * 用途：举报原因。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotBlank；注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java:77-87
     * 非法处理：空 → 400（E1）（拒绝）。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java:77-87。
     */
    @Schema(description = "举报原因")
    @NotBlank(message = "举报原因不能为空")
    private String reason_wsh;
}
