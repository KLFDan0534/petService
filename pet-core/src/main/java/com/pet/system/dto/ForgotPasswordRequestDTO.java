package com.pet.system.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 忘记密码请求体（{@code POST /api/auth/forgot-password}）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 */
@Data
public class ForgotPasswordRequestDTO {
    /**
     * 用途：重置密码时用于定位用户的邮箱或手机号（字段名沿用历史命名 email_wsh）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank}（调用方带 {@code @Valid}，注解生效），但无 {@code @Email} 校验；
     * 合法值：非空字符串，填注册邮箱或注册手机号；约束：非空注解；非法处理：空 → 400，格式错误不拦截，按未找到用户处理。
     */
    @NotBlank(message = "邮箱或手机号不能为空")
    @Schema(description = "邮箱或手机号")
    private String email_wsh;

    /**
     * 用途：Cloudflare Turnstile 人机校验 token。
     * 来源：客户端 JSON（前端好人机校验结果）；必填性：LOGICAL（TurnstileVerifyService 显式校验，非注解强制）；
     * 合法值：能通过 Turnstile 校验的 token；约束：Service 显式调用校验；非法处理：校验失败 → 400/403。
     */
    @Schema(description = "Cloudflare Turnstile 人机校验 token")
    private String turnstileToken;
}
