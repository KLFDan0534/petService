package com.pet.system.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 刷新令牌请求体（{@code POST /api/auth/refresh}）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 */
@Data
public class RefreshTokenRequestDTO {
    /**
     * 用途：用于换取新访问令牌的刷新令牌。
     * 来源：客户端 JSON（登录响应下发）；必填性：HARD {@code @NotBlank}（调用方带 {@code @Valid}，注解生效）；
     * 合法值：非空且 Redis 中未失效的令牌；约束：非空注解 + Redis 有效性校验；
     * 非法处理：空 → 400；无效/已失效 → 400。
     */
    @NotBlank(message = "刷新令牌不能为空")
    @Schema(description = "刷新令牌")
    private String refresh_token_wsh;
}
