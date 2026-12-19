package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 商家营业时间按星期几 upsert（新增或更新）请求。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class BusinessHoursUpsertRequestDTO {
    /** 合法值：无注解；作为 upsert 唯一键。；非法处理：任意 Integer 参与查询/落库（STORED）。 */
    @Schema(description = "星期几")
    private Integer day_of_week_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "营业开始时间")
    private LocalTime open_time_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "营业结束时间")
    private LocalTime close_time_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "是否休息")
    private Integer is_closed_wsh;
}
