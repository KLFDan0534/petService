package com.pet.system.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 修改邮箱请求体（登录用户端点）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 */
@Getter
@Setter
public class UserUpdateEmailRequestDTO {
    /**
     * 用途：新邮箱。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Email}（调用方带 {@code @Valid}，注解生效）；
     * 合法值：非空且合法邮箱格式；约束：非空 + 邮箱格式注解；
     * 非法处理：空/格式错 → 400（E1）；含 {@code ***} 的掩码值被服务端视为「未修改」，不落库（IGNORED）。
     */
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email")
    @Schema(description = "邮箱")
    private String email_wsh;
}
