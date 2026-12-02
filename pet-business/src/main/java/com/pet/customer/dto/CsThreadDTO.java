package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 【业务会话线程】投诉/工单维度的独立会话。
 * <p>
 * 同一用户的不同投诉/工单各自成为一条线程，客服端会话列表按业务对象区分展示，
 * 避免同一用户的多张工单/投诉混在同一个普通聊天里。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class CsThreadDTO {
    /**
     * 用途：complaint | ticket。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "业务类型: complaint / ticket")
    private String type_wsh;
    /**
     * 用途：业务ID（投诉ID或工单ID）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "业务ID（投诉ID或工单ID）")
    private Long biz_id_wsh;
    /**
     * 用途：业务标题。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "业务标题")
    private String title_wsh;
    /**
     * 用途：对方用户ID（投诉人/工单发起人）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "对方用户ID（投诉人/工单发起人）")
    private Long other_user_id_wsh;
    /**
     * 用途：对方用户名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "对方用户名称")
    private String other_user_name_wsh;
    /**
     * 用途：继承投诉/工单状态。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "业务状态: pending/processing/resolved/rejected 或 ticket 状态")
    private String status_wsh;
    /**
     * 用途：关联订单号。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "关联订单号")
    private String order_no_wsh;
    /**
     * 用途：最近消息内容。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "最近消息内容")
    private String last_message_wsh;
    /**
     * 用途：最近消息时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "最近消息时间")
    private LocalDateTime last_time_wsh;
    /**
     * 用途：未读消息数（发给当前用户且未读）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:288-340。
     */
    @Schema(description = "未读消息数（发给当前用户且未读）")
    private long unread_count_wsh;
}
