package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 商家新建看护者档案请求；手机号由登录用户覆盖，状态由服务端固定。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class KeeperCreateRequestDTO {
    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "看护者名称")
    private String name_wsh;

    /** 合法值：客户端值不被信任。；非法处理：用 token 用户手机号覆盖（:221/:243）（OVERWRITTEN）。 */
    @Schema(description = "手机号")
    private String phone_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "头像")
    private String avatar_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "从业经验年数")
    private Integer experience_years_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "最大接单数量")
    private Integer max_pets_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "简介")
    private String bio_wsh;

    /** 合法值：必须存在商家。；非法处理：缺 → Service BusinessException（:198-203）（拒绝）；注意 BusinessException(String) 默认 code=500，属错误码误报。 */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;

    /** 合法值：无限制。；非法处理：Service 未读取，不落库（IGNORED）。 */
    @Schema(description = "资质图片")
    private String qualification_image_wsh;
}
