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
    /** 合法值：终态幂等/拒绝覆盖。；非法处理：resolved/rejected 再处理 → 400（:697-698）（拒绝）。 */
    @jakarta.validation.constraints.NotBlank(message = "请填写处理意见")
    @Schema(description = "处理结果")
    private String result_wsh;
}
