package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员审核商家入驻状态（待审核/通过/拒绝）请求。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 * <p>状态合法值依据 StatusCode：MERCHANT_PENDING(0)/MERCHANT_APPROVED(1)/MERCHANT_REJECTED(2)。
 */
@Getter
@Setter
public class MerchantStatusRequestDTO {
    /** 合法值：0|1|2。；非法处理：null/其他值 → BusinessException(400,"商家状态无效")（:348-345）（拒绝）。 */
    @Schema(description = "商家审核状态：0待审核 1已通过 2已拒绝")
    private Integer status_wsh;
}
