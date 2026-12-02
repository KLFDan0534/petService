package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天消息响应，由服务端从消息实体投影。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ChatMessageDTO {
    /**
     * 用途：消息ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）。
     */
    @Schema(description = "消息ID")
    private Long id_wsh;
    /**
     * 用途：发送者用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）。
     */
    @Schema(description = "发送者用户ID")
    private Long from_user_id_wsh;
    /**
     * 用途：接收者用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）。
     */
    @Schema(description = "接收者用户ID")
    private Long to_user_id_wsh;
    /**
     * 用途：订单ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）。
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    /**
     * 用途：消息内容。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）。
     */
    @Schema(description = "消息内容")
    private String content_wsh;
    /**
     * 用途：text/image/video/file（normalizeType 白名单）。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）。
     */
    @Schema(description = "消息类型")
    private String type_wsh;
    /**
     * 用途：文件URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）。
     */
    @Schema(description = "文件URL")
    private String file_url_wsh;
    /**
     * 用途：0 未读 / 1 已读。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）。
     */
    @Schema(description = "是否已读")
    private Integer read_wsh;
    /**
     * 用途：创建时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:266-274（entity → DTO）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
