package com.pet.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 实名认证审核请求体（管理员审核通过 / 驳回时携带备注）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody(required=false)}），两个审核端点均未加 {@code @Valid}；
 * 本类无校验注解，若后续加注解，其生效也取决于调用方是否补上 {@code @Valid}。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO。
 * 空 body 处理：Controller 有 null 保护（{@code body != null ? remark : null}），不会 NPE→500。
 */
@Getter
@Setter
public class RealNameReviewRequestDTO {
    /**
     * 用途：审核备注，驳回时存为 {@code reject_reason_wsh}。
     * 来源：客户端 JSON；必填性：SOFT，可选（无注解）；合法值：无校验（待确认）；约束：无长度/格式校验；
     * 非法处理：body 缺失或字段为 null → 按空备注处理（STORED 为 null），不拦截；注解取决于调用方 {@code @Valid}（当前缺失）。
     */
    @Schema(description = "审核备注")
    private String remark_wsh;
}
