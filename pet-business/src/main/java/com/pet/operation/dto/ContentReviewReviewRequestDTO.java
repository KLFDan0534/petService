package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 审核举报记录请求，请求体可为 null，备注可选。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 * <p>审核状态合法值来自 ReviewStatus：pending/approved/rejected；approve/reject 无前置态判断且无 CAS。
 */
@Getter
@Setter
public class ContentReviewReviewRequestDTO {
    /**
     * 用途：审核备注。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：可选审核备注。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/ContentReviewServiceImpl.java:99-116
     * 非法处理：body 可为 null；null → 不写备注。
     * 来源：pb:operation/service/impl/ContentReviewServiceImpl.java:99-116。
     */
    @Schema(description = "审核备注")
    private String remark_wsh;
}
