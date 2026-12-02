package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 通知响应；related_id_wsh 的含义由 type_wsh 决定（多态关联）。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class NotificationDTO {
    /**
     * 用途：通知ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "通知ID")
    private Long id_wsh;
    /**
     * 用途：用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /**
     * 用途：目标用户昵称或用户名。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "目标用户昵称或用户名")
    private String user_name_wsh;
    /**
     * 用途：通知标题。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "通知标题")
    private String title_wsh;
    /**
     * 用途：通知内容。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "通知内容")
    private String content_wsh;
    /**
     * 用途：order_feedback/order_fulfillment/notice/complaint/ticket；related_id_wsh 含义随之变化。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "通知类型")
    private String type_wsh;
    /**
     * 用途：是否已读（0-未读 1-已读）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "是否已读（0-未读 1-已读）")
    private Integer is_read_wsh;
    /**
     * 用途：关联业务ID（多态关联，含义由 type_wsh 决定：order_feedback/order_fulfillment=订单ID，notice=公告ID，complaint=投诉ID，ticket=工单ID；无关联业务时为空）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "关联业务ID（多态关联，含义由 type_wsh 决定：order_feedback/order_fulfillment=订单ID，notice=公告ID，complaint=投诉ID，ticket=工单ID；无关联业务时为空）")
    private Long related_id_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/NotificationServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}