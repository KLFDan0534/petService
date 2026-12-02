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
    /**
     * 用途：地址标签。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）
     * 非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）。
     */
    @Schema(description = "地址标签")
    private String label_wsh;

    /**
     * 用途：联系人姓名。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）
     * 非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）。
     */
    @Schema(description = "联系人姓名")
    private String name_wsh;

    /**
     * 用途：联系电话。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）
     * 非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）。
     */
    @Schema(description = "联系电话")
    private String phone_wsh;

    /**
     * 用途：地址。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）
     * 非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）。
     */
    @Schema(description = "地址")
    private String address_wsh;

    /**
     * 用途：详细地址。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）
     * 非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）。
     */
    @Schema(description = "详细地址")
    private String detail_wsh;

    /**
     * 用途：纬度。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）
     * 非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）。
     */
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;

    /**
     * 用途：经度。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）
     * 非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）。
     */
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;

    /**
     * 用途：是否默认。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）
     * 非法处理：null 表示不更新；仅非 null 字段覆盖到实体（OVERWRITTEN）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:119-134（仅非 null 覆盖，null=不更新）。
     */
    @Schema(description = "是否默认")
    private Integer is_default_wsh;
}
