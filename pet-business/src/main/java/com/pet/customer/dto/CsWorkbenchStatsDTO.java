package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 【客服工作台统计】当前客服的工作量概览。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class CsWorkbenchStatsDTO {
    /**
     * 用途：待处理工单数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）。
     */
    @Schema(description = "待处理工单数")
    private long pending_tickets_wsh;
    /**
     * 用途：我处理中的工单数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）。
     */
    @Schema(description = "我处理中的工单数")
    private long my_processing_tickets_wsh;
    /**
     * 用途：待处理投诉数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）。
     */
    @Schema(description = "待处理投诉数")
    private long pending_complaints_wsh;
    /**
     * 用途：今日已解决工单数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）。
     */
    @Schema(description = "今日已解决工单数")
    private long resolved_tickets_today_wsh;
    /**
     * 用途：今日已处理投诉数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）。
     */
    @Schema(description = "今日已处理投诉数")
    private long resolved_complaints_today_wsh;
    /**
     * 用途：服务商家数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:105-114（count 聚合）。
     */
    @Schema(description = "服务商家数")
    private long merchant_count_wsh;
}
