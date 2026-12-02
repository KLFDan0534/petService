package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 一轮对话的处理结果。
 * <p>
 * {@code status_wsh}：{@code await_confirm}（方案已就绪，可确认下单）/
 * {@code collecting}（还缺信息，看 next_action）/
 * {@code failed}（模型不可用或两次都没解析出合法结构，可让用户重说）。
 * <p>
 * 全部字段由服务端生成（AUTO），非请求绑定；必填性、约束不适用，客户端传值被 IGNORED。
 * 状态字符串双轨：本类用小写 {@code await_confirm}/{@code collecting}/{@code failed}，
 * 与会话详情/摘要中的大写 {@code AWAIT_CONFIRM}/{@code COLLECTING}/{@code CONFIRMED} 并存；消费方需兼容。
 * 模型调用异常或解析两次失败时静默降级为追问，本轮槽位不被合并（丢槽位）。
 */
@Getter
@Setter
public class AgentTurnResult {

    /** 会话ID。来源：服务端会话（AUTO）；首轮失败时为 null（不入库）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "会话ID；首轮失败时为 null（不入库）")
    private String session_id_wsh;

    /** 助手回复文本。来源：服务端生成（AUTO，降级时为固定追问文案）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "助手回复文本")
    private String reply_wsh;

    /** 回合状态。来源：服务端生成（AUTO）；合法值：await_confirm / collecting / failed（小写，与会话状态大写双轨）；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "await_confirm / collecting / failed")
    private String status_wsh;

    /** 下一步动作。来源：服务端确定性计算（AUTO，沿用既有 next_action 取值）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "下一步动作（沿用既有 next_action 枚举）")
    private String next_action_wsh;

    /** 是否需要用户补充信息。来源：服务端判定（AUTO）；合法值：true/false；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "是否需要用户补充信息")
    private Boolean requires_user_input_wsh;

    /** 方案卡片。来源：服务端会话状态（AUTO）；仅 {@code await_confirm} 时返回，其余状态为 null；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "方案卡片；仅 await_confirm 时返回")
    private AgentPlanResult plan_card;

    /** 本轮执行日志。来源：服务端执行过程（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "本轮执行日志")
    private List<String> logs;
}
