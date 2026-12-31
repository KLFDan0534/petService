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

    /** 合法值：0 或 1。；非法处理：非法值 → BusinessException 400（:214-220）（拒绝）。 */
    @Schema(description = "是否接受未来预约: 0-关闭 1-开启(仅商家本人或管理员可修改)")
    private Integer future_booking_enabled_wsh;

    @Schema(description = "是否要求打卡后才能接单: 0-关闭 1-开启(仅商家本人或管理员可修改)")
    private Integer attendance_required_wsh;

    @Schema(description = "新申请寄养员的每人接待上限", type = "integer", minimum = "1")
    private Number default_max_pets_wsh;
}
