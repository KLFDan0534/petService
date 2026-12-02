package com.pet.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 修改真实姓名/身份证号请求体（登录用户端点）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 * 副作用：提交后服务端将实名状态重置为待审核（来源：UserProfileConstants 的 1-pending）。
 */
@Getter
@Setter
public class UserUpdateRealNameRequestDTO {
    /**
     * 用途：真实姓名。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank}（调用方带 {@code @Valid}，注解生效）；
     * 合法值：非空字符串；约束：非空注解；非法处理：空 → 400。
     */
    @NotBlank(message = "Real name is required")
    @Schema(description = "真实姓名")
    private String real_name_wsh;

    /**
     * 用途：身份证号。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Pattern}（身份证正则）（调用方带 {@code @Valid}，注解生效）；
     * 合法值：符合正则的 18 位身份证号（来源：字段注解正则，地区/校验码规则以正则为准）；约束：非空 + 格式注解；
     * 非法处理：格式错 → 400；提交成功后实名状态重置为待审核（1）。
     */
    @NotBlank(message = "ID card number is required")
    @Pattern(regexp = "^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[0-9Xx]$", message = "Invalid ID card number")
    @Schema(description = "身份证号")
    private String id_card_no_wsh;
}
