package com.pet.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 设置支付密码请求体（登录用户端点）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 */
@Getter
@Setter
public class UserPaymentPasswordRequestDTO {
    /**
     * 用途：6 位数字支付密码，服务端 BCrypt 加密存储。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Pattern(^\d{6}$)}（调用方带 {@code @Valid}，注解生效）；
     * 合法值：恰好 6 位数字；约束：非空 + 格式注解 + BCrypt 加密；非法处理：空/格式错 → 400（E1）。
     */
    @NotBlank(message = "Payment password is required")
    @Pattern(regexp = "^\\d{6}$", message = "Payment password must be 6 digits")
    @Schema(description = "支付密码")
    private String payment_password_wsh;
}
