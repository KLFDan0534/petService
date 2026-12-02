package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 会话详情：刷新页面 / 切换历史会话时，一次性恢复消息、状态与方案卡片。
 * <p>
 * 全部字段由服务端构造（AUTO），非请求绑定；必填性、约束不适用，客户端传值被 IGNORED。
 * 状态字符串双轨：本类 {@code status_wsh} 用大写 {@code COLLECTING}/{@code AWAIT_CONFIRM}/{@code CONFIRMED}
 * （来自 {@code agent_session_wsh.status_wsh}），而回合结果/方案卡片用小写 {@code collecting}/{@code await_confirm}/{@code failed}；
 * 且会话状态由 {@code AgentSessionState.status}（普通 String，无白名单）直写落库，非法值可被 STORED 并使会话卡死。
 */
@Getter
@Setter
public class AgentSessionDetail {

    /** 会话ID。来源：服务端会话（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "会话ID")
    private String session_id_wsh;

    /** 标题。来源：服务端按首条用户输入截断生成（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "标题")
    private String title_wsh;

    /** 会话状态。来源：服务端从状态列读取（AUTO）；合法值：COLLECTING / AWAIT_CONFIRM / CONFIRMED（大写，与回合结果小写双轨）；状态字符串无白名单、直写落库，非法值会 STORED 并使会话卡死；客户端传值 IGNORED。 */
    @Schema(description = "COLLECTING / AWAIT_CONFIRM / CONFIRMED")
    private String status_wsh;

    /** 下一步动作。来源：服务端确定性计算（AUTO，沿用既有 next_action 取值）；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "下一步动作")
    private String next_action_wsh;

    /** 是否需要用户补充信息。来源：服务端判定（AUTO）；合法值：true/false；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "是否需要用户补充信息")
    private Boolean requires_user_input_wsh;

    /** 当前方案卡片。来源：服务端从会话状态还原（AUTO）；已下单或还在收集中可能为 null；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "当前方案卡片；已下单或还在收集中可能为 null")
    private AgentPlanResult plan_card;

    /** 消息列表。来源：服务端聊天历史（AUTO，按时间正序）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "消息列表（按时间正序）")
    private List<AgentMessageVO> messages;

    /** 创建时间。来源：服务端会话（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /** 最后活动时间。来源：服务端会话（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "最后活动时间")
    private LocalDateTime updated_at_wsh;
}
