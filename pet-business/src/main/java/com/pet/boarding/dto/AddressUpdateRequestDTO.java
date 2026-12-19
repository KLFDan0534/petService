package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 部分更新地址请求，仅非 null 字段覆盖实体，null 表示不更新。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class AddressUpdateRequestDTO {
    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。 */
    @Schema(description = "地址标签")
    private String label_wsh;

    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。 */
    @Schema(description = "联系人姓名")
    private String name_wsh;

    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。 */
    @Schema(description = "联系电话")
    private String phone_wsh;

    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。 */
    @Schema(description = "地址")
    private String address_wsh;

    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。 */
    @Schema(description = "详细地址")
    private String detail_wsh;

    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。 */
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;

    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。 */
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;

    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。 */
    @Schema(description = "是否默认")
    private Integer is_default_wsh;
}
