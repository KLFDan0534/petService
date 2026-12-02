package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 【客服服务商家】客服当前服务的一家商家及其待办数量。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>merchant_status_wsh 为商家审核状态（StatusCode：0=待审核、1=通过、2=拒绝）。
 */
@Data
public class CsMerchantDTO {
    /**
     * 用途：商家ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：商家名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146。
     */
    @Schema(description = "商家名称")
    private String merchant_name_wsh;
    /**
     * 用途：商家状态。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146。
     */
    @Schema(description = "商家状态")
    private Integer merchant_status_wsh;
    /**
     * 用途：该商家待处理工单数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146。
     */
    @Schema(description = "该商家待处理工单数")
    private long pending_ticket_count_wsh;
    /**
     * 用途：该商家待处理投诉数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:142-146。
     */
    @Schema(description = "该商家待处理投诉数")
    private long pending_complaint_count_wsh;
}
