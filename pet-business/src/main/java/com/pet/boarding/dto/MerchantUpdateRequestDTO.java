package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 商家资料更新请求，仅非 null 字段覆盖；营业开关仅商家本人或管理员可改。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class MerchantUpdateRequestDTO {
    /**
     * 用途：商家名称。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）。
     */
    @Schema(description = "商家名称")
    private String name_wsh;

    /**
     * 用途：手机号。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）。
     */
    @Schema(description = "手机号")
    private String phone_wsh;

    /**
     * 用途：地址。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）。
     */
    @Schema(description = "地址")
    private String address_wsh;

    /**
     * 用途：纬度。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）。
     */
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;

    /**
     * 用途：经度。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）。
     */
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;

    /**
     * 用途：描述。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）。
     */
    @Schema(description = "描述")
    private String description_wsh;

    /**
     * 用途：是否接受未来预约: 0-关闭 1-开启(仅商家本人或管理员可修改)。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：0 或 1。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）
     * 非法处理：非法值 → BusinessException 400（:214-220）（拒绝）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:208-220（仅非 null 覆盖）。
     */
    @Schema(description = "是否接受未来预约: 0-关闭 1-开启(仅商家本人或管理员可修改)")
    private Integer future_booking_enabled_wsh;
}
