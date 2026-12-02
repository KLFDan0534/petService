package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 工单详情响应，含处理人、发起用户与商家名称。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>status_wsh 合法值来自 TicketServiceImpl 私有常量：pending/processing/resolved/closed；category/priority 为 DTO/schema 字面量。
 */
@Data
public class TicketDTO {
    /**
     * 用途：工单ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "工单ID")
    private Long id_wsh;
    /**
     * 用途：用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /**
     * 用途：所属商家ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;
    /**
     * 用途：关联订单ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "关联订单ID")
    private Long order_id_wsh;
    /**
     * 用途：工单标题。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "工单标题")
    private String title_wsh;
    /**
     * 用途：工单内容。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "工单内容")
    private String content_wsh;
    /**
     * 用途：工单分类。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "工单分类")
    private String category_wsh;
    /**
     * 用途：工单优先级。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "工单优先级")
    private String priority_wsh;
    /**
     * 用途：pending/processing/resolved/closed。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "工单状态")
    private String status_wsh;
    /**
     * 用途：处理结果。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "处理结果")
    private String result_wsh;
    /**
     * 用途：处理人ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "处理人ID")
    private Long assignee_id_wsh;
    /**
     * 用途：发起用户名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "发起用户名称")
    private String user_name_wsh;
    /**
     * 用途：所属商家名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "所属商家名称")
    private String merchant_name_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    /**
     * 用途：更新时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:673-696
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:673-696。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
