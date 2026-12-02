package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 投诉证据聚合统计响应，由服务端按订单汇总消息与服务记录。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ComplaintEvidenceSummaryDTO {
    /**
     * 用途：订单ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）。
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：订单号。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）。
     */
    @Schema(description = "订单号")
    private String order_no_wsh;
    /**
     * 用途：订单状态。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）。
     */
    @Schema(description = "订单状态")
    private String order_status_wsh;
    /**
     * 用途：聊天消息数量。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）。
     */
    @Schema(description = "聊天消息数量")
    private Long chat_message_count_wsh;
    /**
     * 用途：服务记录数量。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）。
     */
    @Schema(description = "服务记录数量")
    private Long care_record_count_wsh;
    /**
     * 用途：最新聊天时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）。
     */
    @Schema(description = "最新聊天时间")
    private LocalDateTime latest_chat_time_wsh;
    /**
     * 用途：最新服务记录时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:810-830（聚合统计）。
     */
    @Schema(description = "最新服务记录时间")
    private LocalDateTime latest_care_record_time_wsh;
}
