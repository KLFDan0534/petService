package com.pet.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 修改手机号请求体（登录用户端点）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 */
@Getter
@Setter
public class UserUpdatePhoneRequestDTO {
    /**
     * 用途：新手机号（唯一）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Pattern(^1[3-9]\d{9}$)}（调用方带 {@code @Valid}，注解生效）
     * + Service 唯一性校验；合法值：中国大陆 11 位手机号且未被其他用户绑定；约束：非空 + 格式注解 + 唯一性；
     * 非法处理：空/格式错 → 400，已被绑定 → 400。
     */
    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "Invalid phone number")
    @Schema(description = "手机号")
    private String phone_wsh;
}
