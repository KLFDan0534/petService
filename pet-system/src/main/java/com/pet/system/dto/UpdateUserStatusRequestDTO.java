package com.pet.system.dto;

import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 管理员修改用户状态请求体（{@code PUT /api/users/{id}/status}）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效（但只保证非空）。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 * 风险（P1，非 P0）：DTO 仅 {@code @NotNull}、无 {@code @Min/@Max} 白名单，Service 直接写库，DB 无 CHECK，
 * 管理员可写任意整数；但端点有 {@code @PreAuthorize("hasRole('ADMIN')")}，普通用户无法调用，不构成提权。
 * 业务异常多经 {@code BusinessException(String)} 抛出，其默认 code=500 被映射为 HTTP 500，属错误码误报。
 */
@Data
public class UpdateUserStatusRequestDTO {
    /**
     * 用途：目标用户状态，写入 {@code user_wsh.status_wsh}。
     * 来源：客户端 JSON；必填性：HARD {@code @NotNull}（调用方带 {@code @Valid}，注解生效），但 Service 无值域校验；
     * 合法值：来源：{@code StatusCode.USER_BANNED(0)} 禁用 / {@code USER_ACTIVE(1)} 启用（注册默认 1）；约束：DB TINYINT 无 CHECK；
     * 非法处理：缺失 → 400；任意 Integer（如 5/99）原样 STORED，登录仅判断 {@code ==USER_BANNED(0)} 才拒绝，
     * 非 0 值被当作正常用户 → 封禁语义被绕过（P1，仅管理员可达、不提权）。
     */
    @NotNull(message = "状态不能为空")
    @Schema(description = "用户状态")
    private Integer status_wsh;
}
