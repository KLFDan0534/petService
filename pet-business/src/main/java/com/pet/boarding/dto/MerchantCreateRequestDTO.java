package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 商家入驻申请提交请求；审核状态、门店模式与营业状态由服务端固定。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class MerchantCreateRequestDTO {
    /**
     * 用途：商家名称。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...。
     */
    @Schema(description = "商家名称")
    private String name_wsh;

    /**
     * 用途：手机号。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...。
     */
    @Schema(description = "手机号")
    private String phone_wsh;

    /**
     * 用途：地址。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...。
     */
    @Schema(description = "地址")
    private String address_wsh;

    /**
     * 用途：纬度。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...。
     */
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;

    /**
     * 用途：经度。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...。
     */
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;

    /**
     * 用途：描述。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...。
     */
    @Schema(description = "描述")
    private String description_wsh;

    /**
     * 用途：营业执照（与 qualification_image 取首个非空）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...。
     */
    @Schema(description = "营业执照")
    private String business_license_wsh;

    /**
     * 用途：资质图片。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：与 business_license 二选一。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...
     * 非法处理：作为 business_license 回退值（:178）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...。
     */
    @Schema(description = "资质图片")
    private String qualification_image_wsh;

    /**
     * 用途：是否接受未来预约。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：0/1；null 默认 1。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...
     * 非法处理：任意 Integer 直接落库，无范围校验（:182-184）（STORED）。
     * 来源：pb:boarding/service/impl/MerchantServiceImpl.java:170-182（status/store_mode/store_statu...。
     */
    @Schema(description = "是否接受未来预约: 0-关闭 1-开启(缺省默认开启)")
    private Integer future_booking_enabled_wsh;
}
