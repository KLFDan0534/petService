package com.pet.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

/**
 * 设置用户角色请求体（管理员端点）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 */
@Data
public class SetUserRolesRequestDTO {
    /**
     * 用途：要授予该用户的角色ID集合（全量替换）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotNull}（调用方带 {@code @Valid}，注解生效）+ Service 业务校验；
     * 合法值：存在的角色ID，且不得包含客服角色（CUSTOMER_SERVICE，禁止手工授予）；约束：非空注解 + 客服角色黑名单；
     * 非法处理：缺失 → 400；命中客服角色 → 400；集合中的 null 元素被跳过（不报错）。
     */
    @NotNull(message = "角色ID列表不能为空")
    @Schema(description = "角色ID列表")
    private List<Long> role_ids_wsh;
}
