package com.pet.boarding.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 创建收货/联系人地址请求，用于用户新增寄养联系人与地址信息。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class AddressCreateRequestDTO {
    /**
     * 用途：地址标签。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）
     * 非法处理：缺失/空 → @Valid 拒绝（MethodArgumentNotValidException → 400，E1）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）。
     */
    @Schema(description = "地址标签")
    @NotBlank
    private String label_wsh;

    /**
     * 用途：联系人姓名。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）
     * 非法处理：缺失/空 → @Valid 拒绝（MethodArgumentNotValidException → 400，E1）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）。
     */
    @Schema(description = "联系人姓名")
    @NotBlank
    private String name_wsh;

    /**
     * 用途：联系电话。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）
     * 非法处理：缺失/空 → @Valid 拒绝（MethodArgumentNotValidException → 400，E1）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）。
     */
    @Schema(description = "联系电话")
    @NotBlank
    private String phone_wsh;

    /**
     * 用途：地址。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）
     * 非法处理：缺失/空 → @Valid 拒绝（MethodArgumentNotValidException → 400，E1）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）。
     */
    @Schema(description = "地址")
    @NotBlank
    private String address_wsh;

    /**
     * 用途：详细地址。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）。
     */
    @Schema(description = "详细地址")
    private String detail_wsh;

    /**
     * 用途：纬度。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）。
     */
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;

    /**
     * 用途：经度。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）。
     */
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;

    /**
     * 用途：是否默认（null 兜底 0）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：0/1；Service 未做范围校验。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）
     * 非法处理：任意 Integer 原样落库（:86-87 仅 null 兜底 0）（STORED）。
     * 来源：pb:boarding/service/impl/AddressServiceImpl.java:78-87（逐字段 set，user_id 由 token 覆盖）。
     */
    @Schema(description = "是否默认")
    private Integer is_default_wsh;
}
