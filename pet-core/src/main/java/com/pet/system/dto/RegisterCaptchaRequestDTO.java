package com.pet.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 注册验证码申请请求体（{@code POST /api/auth/register/captcha}）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 * 风险提示：对应响应（RegisterCaptchaVO.captcha_wsh）无条件明文下发验证码且无环境开关，
 * 前端直接显示「模拟验证码」；本请求体仅接收手机号，相关风险如实标注，未改代码。
 */
@Getter
@Setter
public class RegisterCaptchaRequestDTO {
    /**
     * 用途：接收注册验证码的手机号（服务端据此生成 Redis 验证码 TTL）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Pattern(^1[3-9]\d{9}$)}（调用方带 {@code @Valid}，注解生效）；
     * 合法值：中国大陆 11 位手机号；约束：非空 + 格式注解；非法处理：空/格式错 → 400（E1）。
     */
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    @Schema(description = "手机号")
    private String phone_wsh;
}
