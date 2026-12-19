package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员切换门店营业模式（自动/手动开店/手动停业）请求。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 * <p>合法值来源：MerchantStoreConstants（MODE_AUTO=0 自动、MODE_MANUAL_OPEN=1 手动开店、MODE_MANUAL_CLOSED=2 手动停业）。
 */
@Getter
@Setter
public class MerchantStoreModeRequestDTO {
    /** 合法值：MerchantStoreConstants.MODE_* 白名单。；非法处理：null/其他值 → BusinessException(400,"营业模式无效")（:398-404）（拒绝）。 */
    @Schema(description = "店铺模式")
    private Integer store_mode_wsh;
}
