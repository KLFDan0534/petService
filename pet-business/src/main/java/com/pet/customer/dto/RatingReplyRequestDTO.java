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
    /** 合法值：仅目标所属商家可回复。；非法处理：越权 → 403（:217-234）。 */
    @Schema(description = "回复内容")
    private String reply_wsh;
}
