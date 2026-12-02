package com.pet.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理员重置全部用户密码的请求体（管理员限定端点）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO、不落库。
 * 非法处理：注解失败 → 400（E1 / Service 二次校验 :445）；业务异常多经 {@code BusinessException(String)} 抛出，
 * 其默认 code=500 被映射为 HTTP 500，属错误码误报。
 */
@Getter
@Setter
public class AdminResetAllPasswordsRequestDTO {

    /**
     * 用途：批量重置时所有用户的新登录密码（BCrypt 加密存储）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Size(min=6,max=72)}（调用方带 {@code @Valid}，注解生效），
     * Service 二次校验；合法值：6~72 个字符；约束：长度/非空注解 + Service 二次校验。
     * 非法处理：空或越界 → 400（E1 / Service :445）。
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 72, message = "密码长度必须为6到72个字符")
    @Schema(description = "所有用户的新登录密码")
    private String password_wsh;
}
