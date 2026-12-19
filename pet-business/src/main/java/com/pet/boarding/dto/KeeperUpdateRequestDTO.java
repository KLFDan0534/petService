package com.pet.boarding.dto;

import lombok.Getter;
import lombok.Setter;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 更新看护者档案请求，仅非 null 字段覆盖；status_wsh 当前未被读取。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 * <p>注意：status_wsh 虽在本 DTO 中声明，但 KeeperServiceImpl.update 未读取该字段，提交后不落库（IGNORED）；状态变更应走专用端点。
 */
@Getter
@Setter
public class KeeperUpdateRequestDTO {
    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "看护者名称")
    private String name_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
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

    /** 合法值：无限制。；非法处理：Service 未读取，不落库（IGNORED）。 */
    @Schema(description = "状态")
    private Integer status_wsh;
}
