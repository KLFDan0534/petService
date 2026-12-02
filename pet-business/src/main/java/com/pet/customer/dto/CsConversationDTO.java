package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 【会话摘要】会话列表中的一项：对端用户、最近消息与未读数。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class CsConversationDTO {
    /**
     * 用途：对端用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209。
     */
    @Schema(description = "对端用户ID")
    private Long other_user_id_wsh;
    /**
     * 用途：对端用户名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209。
     */
    @Schema(description = "对端用户名称")
    private String other_user_name_wsh;
    /**
     * 用途：最近消息内容。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209。
     */
    @Schema(description = "最近消息内容")
    private String last_message_wsh;
    /**
     * 用途：最近消息时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209。
     */
    @Schema(description = "最近消息时间")
    private LocalDateTime last_time_wsh;
    /**
     * 用途：未读消息数。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:customer/service/impl/CsWorkbenchServiceImpl.java:205-209。
     */
    @Schema(description = "未读消息数")
    private long unread_count_wsh;
}
