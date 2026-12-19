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
    /** 合法值：@NotBlank；无白名单校验；注解：非空（trim 后非空白）。；非法处理：空 → 400；未知值原样入库（拒绝）。 */
    @Schema(description = "目标类型")
    @NotBlank(message = "目标类型不能为空")
    private String target_type_wsh;

    /** 合法值：@NotNull；注解：非 null。；非法处理：缺 → 400（E1）（拒绝）。 */
    @Schema(description = "目标ID")
    @NotNull(message = "目标ID不能为空")
    private Long target_id_wsh;

    /** 合法值：@NotBlank；注解：非空（trim 后非空白）。；非法处理：空 → 400（E1）（拒绝）。 */
    @Schema(description = "举报原因")
    @NotBlank(message = "举报原因不能为空")
    private String reason_wsh;
}
