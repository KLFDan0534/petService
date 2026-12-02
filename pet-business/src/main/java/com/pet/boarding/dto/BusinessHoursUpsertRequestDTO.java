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
    /**
     * 用途：星期几（唯一键之一）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无注解；作为 upsert 唯一键。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:62-66（逐字段 set，无校验）
     * 非法处理：任意 Integer 参与查询/落库（STORED）。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:62-66（逐字段 set，无校验）。
     */
    @Schema(description = "星期几")
    private Integer day_of_week_wsh;

    /**
     * 用途：营业开始。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:62-66（逐字段 set，无校验）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:62-66（逐字段 set，无校验）。
     */
    @Schema(description = "营业开始时间")
    private LocalTime open_time_wsh;

    /**
     * 用途：营业结束。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:62-66（逐字段 set，无校验）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:62-66（逐字段 set，无校验）。
     */
    @Schema(description = "营业结束时间")
    private LocalTime close_time_wsh;

    /**
     * 用途：是否休息。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:62-66（逐字段 set，无校验）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/BusinessHoursServiceImpl.java:62-66（逐字段 set，无校验）。
     */
    @Schema(description = "是否休息")
    private Integer is_closed_wsh;
}
