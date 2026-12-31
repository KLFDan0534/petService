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
    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "商家名称")
    private String name_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "手机号")
    private String phone_wsh;

    @Schema(description = "交接门店地址，填写时须同时提供经纬度")
    private String address_wsh;

    @Schema(description = "门店纬度，与经度成对提交", minimum = "-90", maximum = "90")
    private BigDecimal latitude_wsh;

    @Schema(description = "门店经度，与纬度成对提交", minimum = "-180", maximum = "180")
    private BigDecimal longitude_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "描述")
    private String description_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "营业执照")
    private String business_license_wsh;

    /** 合法值：与 business_license 二选一。；非法处理：作为 business_license 回退值（:178）。 */
    @Schema(description = "资质图片")
    private String qualification_image_wsh;

    /** 合法值：0/1；null 默认 1。；非法处理：任意 Integer 直接落库，无范围校验（:182-184）（STORED）。 */
    @Schema(description = "是否接受未来预约: 0-关闭 1-开启(缺省默认开启)")
    private Integer future_booking_enabled_wsh;
}
