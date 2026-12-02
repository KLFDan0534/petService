package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 会话中的一条消息（用于刷新页面时恢复聊天记录）。
 * <p>
 * 全部字段由服务端从聊天历史构造（AUTO），非请求绑定；必填性、约束不适用，客户端传值被 IGNORED。
 */
@Getter
@Setter
public class AgentMessageVO {

    /** 角色。来源：服务端消息记录（AUTO）；合法值：{@code user} / {@code assistant}；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "user / assistant")
    private String role_wsh;

    /** 消息内容。来源：服务端消息记录（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "消息内容")
    private String content_wsh;

    /** 消息时间。来源：服务端消息记录（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "消息时间")
    private LocalDateTime created_at_wsh;
}
