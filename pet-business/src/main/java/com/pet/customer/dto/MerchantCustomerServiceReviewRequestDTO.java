package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 审核商家客服申请请求，请求体可为 null。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class MerchantCustomerServiceReviewRequestDTO {
    /** 合法值：trimToNull。；非法处理：空串 → null；body 可为 null（@RequestBody(required=false)）。 */
    @Schema(description = "审核备注")
    private String review_note_wsh;
}
