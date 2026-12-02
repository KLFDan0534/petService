package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 历史会话列表项。
 * <p>
 * 全部字段由服务端构造（AUTO），非请求绑定；必填性、约束不适用，客户端传值被 IGNORED。
 * 状态字符串双轨：本类 {@code status_wsh} 用大写 {@code COLLECTING}/{@code AWAIT_CONFIRM}/{@code CONFIRMED}，
 * 与回合结果中的小写 {@code collecting}/{@code await_confirm}/{@code failed} 并存；状态来自无白名单的普通 String 直写落库。
 */
@Getter
@Setter
public class AgentSessionSummaryVO {

    /** 会话ID。来源：服务端会话（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "会话ID")
    private String session_id_wsh;

    /** 标题。来源：服务端按首条用户输入截断生成（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "标题（首条用户输入截断）")
    private String title_wsh;

    /** 会话状态。来源：服务端状态列（AUTO）；合法值：COLLECTING / AWAIT_CONFIRM / CONFIRMED（大写，与回合结果小写双轨）；状态字符串无白名单、直写落库，非法值会 STORED 并使会话卡死；客户端传值 IGNORED。 */
    @Schema(description = "COLLECTING / AWAIT_CONFIRM / CONFIRMED")
    private String status_wsh;

    /** 创建时间。来源：服务端会话（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /** 最后活动时间。来源：服务端会话（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "最后活动时间")
    private LocalDateTime updated_at_wsh;
}
