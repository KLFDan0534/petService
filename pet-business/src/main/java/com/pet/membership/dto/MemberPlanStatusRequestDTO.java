package com.pet.membership.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 会员套餐启用/停用请求：管理端 PUT /api/member-plans/{id}/status 切换套餐状态。
 * 使用场景：套餐上下架；Controller 使用 @Valid @RequestBody（MemberPlanController.java:225），字段注解生效。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at 等服务端自动字段；Service 的 BusinessException(String) 默认 code=500（本路径显式使用 400）。
 */
@Getter
@Setter
@Schema(description = "Member plan status request")
public class MemberPlanStatusRequestDTO {
    /** 约束：Service 白名单校验（normalizeStatus）；非法处理：缺/非 0/1 抛 400。 */
    @NotNull(message = "Plan status cannot be empty")
    @Schema(description = "0 disabled, 1 enabled")
    private Integer status_wsh;
}
