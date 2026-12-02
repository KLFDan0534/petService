package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 通过 SSE 推送的聊天消息事件投影。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Getter
@Setter
public class ChatMessageEventDTO {
    /**
     * 用途：消息ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）。
     */
    @Schema(description = "消息ID")
    private Long message_id_wsh;
    /**
     * 用途：订单ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）。
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：发送者用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）。
     */
    @Schema(description = "发送者用户ID")
    private Long from_user_id_wsh;
    /**
     * 用途：发送者昵称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）。
     */
    @Schema(description = "发送者昵称")
    private String from_user_name_wsh;
    /**
     * 用途：接收者用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）。
     */
    @Schema(description = "接收者用户ID")
    private Long to_user_id_wsh;
    /**
     * 用途：继承消息类型 text/image/video/file。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）。
     */
    @Schema(description = "消息类型")
    private String type_wsh;
    /**
     * 用途：消息内容。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）。
     */
    @Schema(description = "消息内容")
    private String content_wsh;
    /**
     * 用途：图片附件URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）。
     */
    @Schema(description = "图片附件URL")
    private String file_url_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/ChatEventBroadcaster.java:93-110（SSE 事件投影）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
