package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 商家回复评价请求，仅目标所属商家可回复。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class RatingReplyRequestDTO {
    /**
     * 用途：回复内容。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：仅目标所属商家可回复。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:customer/service/impl/RatingServiceImpl.java:213-238
     * 非法处理：越权 → 403（:217-234）。
     * 来源：pb:customer/service/impl/RatingServiceImpl.java:213-238。
     */
    @Schema(description = "回复内容")
    private String reply_wsh;
}
