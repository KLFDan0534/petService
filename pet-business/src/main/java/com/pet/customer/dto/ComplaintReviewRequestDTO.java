package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 处理投诉请求，终态（resolved/rejected）不可再改变。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class ComplaintReviewRequestDTO {
    /**
     * 用途：处理结论（终态不可改）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：终态幂等/拒绝覆盖。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:685-705
     * 非法处理：resolved/rejected 再处理 → 400（:697-698）（拒绝）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:685-705。
     */
    @Schema(description = "处理结果")
    private String result_wsh;
}
