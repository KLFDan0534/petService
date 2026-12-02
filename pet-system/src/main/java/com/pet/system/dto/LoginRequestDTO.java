package com.pet.system.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 登录请求体（{@code POST /api/auth/login}）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 * 合法性说明：状态为 {@code StatusCode.USER_BANNED(0)} 的账号在登录时被拒绝（{@code ==0} 判断）；
 * 其他整数（含非法写入的 99）不被拒绝，详见 UpdateUserStatusRequestDTO 的 P1 说明。
 */
@Getter
@Setter
public class LoginRequestDTO {
    /**
     * 用途：登录用户名。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank}（调用方带 {@code @Valid}，注解生效）；
     * 合法值：trim 后非空白；约束：非空注解 + BCrypt/用户查询校验；非法处理：空 → 400，账号不存在或密码错 → 401。
     */
    @NotBlank(message = "Username is required")
    @Schema(description = "用户名")
    private String username_wsh;

    /**
     * 用途：登录密码（BCrypt 比对）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank}（调用方带 {@code @Valid}，注解生效）；
     * 合法值：非空字符串；约束：BCrypt 比对；非法处理：空 → 400，密码错误 → 401。
     */
    @NotBlank(message = "Password is required")
    @Schema(description = "密码")
    private String password_wsh;

    /**
     * 用途：Cloudflare Turnstile 人机校验 token。
     * 来源：客户端 JSON；必填性：LOGICAL（Service 显式校验）；合法值：能通过 Turnstile 校验的 token；
     * 约束：Service 显式调用；非法处理：校验失败 → 400/403。
     */
    @Schema(description = "Cloudflare Turnstile 人机校验 token")
    private String turnstileToken;
}
