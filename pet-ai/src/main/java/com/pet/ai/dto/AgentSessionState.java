package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 智能下单会话的结构化状态，序列化后存在 agent_session_wsh.state_json_wsh。
 * <p>
 * 这是「多轮」的载体：每轮只 patch {@code intent}，未提及字段沿用旧值，
 * 再由服务端重新匹配与报价得到新的 {@code plan}。LLM 不参与价格、不参与状态判断。
 * <p>
 * 来源与隔离：本类由服务端私有 ObjectMapper（AgentSessionStoreImpl.java:33,95-105）反序列化 state_json，
 * 与 HTTP 请求侧 Jackson 隔离——HTTP 未知字段为 IGNORED，此处未知字段会抛 {@code UnrecognizedPropertyException}，
 * 被 catch 后退回空状态（静默降级丢槽位）。LLM 调用/解析失败同样返回 null patch，本轮槽位不被合并（丢槽位）。
 * 状态风险：{@code status} 为普通 String、无值域白名单，却被直写状态列；大写会话状态与小写回合状态双轨并存，
 * 非法值可被 STORED 并使会话卡死（详见 status 字段注释）。
 */
@Data
public class AgentSessionState {

    /** 用户意图 / 槽位（LLM 增量抽取的结果，null 表示「本轮没提」，不是「清空」）。来源：私有 ObjectMapper 反序列化的 LLM 输出；必填性：LOGICAL（Service 合并时仅非空值覆盖旧槽位）；合法值：无白名单（Intent 各字段自身约束见 AgentPromptResult）；约束：逐字段 patch；非法处理：解析失败/调用异常 → 降级追问且本轮槽位丢失，未知 JSON 字段 → 退回空状态。 */
    @Schema(description = "用户意图槽位")
    private AgentPromptResult intent;

    /** 当前方案（字段齐全时才有值；缺字段时为 null）。来源：服务端匹配与报价（AUTO）；必填性/合法值/约束不适用；非法处理：缺字段则不生成方案，追问补齐。 */
    @Schema(description = "当前方案")
    private AgentPlanSnapshot plan;

    /** COLLECTING / AWAIT_CONFIRM / CONFIRMED（来源：AgentServiceImpl 状态常量，大写）。来源：服务端状态机写入 state_json 并直写状态列；必填性：无注解/无白名单校验（Service 直接 set）；合法值：COLLECTING / AWAIT_CONFIRM / CONFIRMED；约束：DB 无 CHECK，续轮更新带 {@code status <> 'CONFIRMED'} 条件；非法处理：非法字符串（如 unknown）原样 STORED，后续状态判断全部落空 → 会话卡死且无明确错误提示；与回合结果的小写字面量双轨。 */
    @Schema(description = "会话状态")
    private String status;

    /** 现有 next_action 枚举，服务端确定性计算。来源：服务端计算（AUTO）；必填性：不适用；合法值：ask_requirement / ask_pet_identity / ask_days / ask_location / ask_payment_password / paid / manual_payment 等（来源：现有 next_action 约定，完整集合待确认）；约束：服务端确定性赋值；非法处理：非法值不影响落库，但前端可能无对应分支。 */
    @Schema(description = "下一步动作")
    private String nextAction;

    /** 本轮助手回复，刷新页面时可直接回放。来源：服务端生成（AUTO）；必填性/合法值/约束不适用；非法处理：降级时写入固定追问文案。 */
    @Schema(description = "本轮助手回复")
    private String reply;

    /** 每轮执行日志。来源：服务端执行过程（AUTO）；必填性/合法值/约束不适用；降级/异常分支追加说明。 */
    @Schema(description = "执行日志")
    private List<String> logs = new ArrayList<>();

    /** 首次定位后沿用，避免每轮都要求前端传坐标。来源：首轮 AgentMessageRequestDTO（客户端 JSON，SOFT 无范围校验）；必填性：可空；合法值：无范围校验（待确认合法区间）；约束：本轮坐标齐全才覆盖，否则沿用；非法处理：原样写入 state。 */
    @Schema(description = "纬度")
    private Double latitude;

    /** 经度。来源/必填性/合法值/约束/非法处理同纬度；需与纬度同时存在才覆盖。 */
    @Schema(description = "经度")
    private Double longitude;

    /** 定位地址。来源：首轮 AgentMessageRequestDTO（客户端 JSON，{@code @Size(max=200)}）；必填性：SOFT，可空；合法值：长度 ≤200；约束：仅展示；非法处理：超长时注解生效的前提下由调用方拒绝。 */
    @Schema(description = "定位地址")
    private String address;

    /** 本轮 LLM 修复重试次数（每轮重置，仅诊断用）。来源：服务端计数（AUTO）；必填性/合法值/约束不适用。 */
    @Schema(description = "本轮修复重试次数")
    private Integer llmRetryCount = 0;

    /** 首条原始输入，用于会话标题与订单备注。来源：首轮 AgentMessageRequestDTO.content_wsh（客户端 JSON，HARD {@code @NotBlank} + {@code @Size(max=500)}）；必填性：首轮必填；合法值：≤500 字符；约束：写入订单备注前 HTML 转义；非法处理：空/超长 → 400。 */
    @Schema(description = "首条原始输入")
    private String firstUserInput;

    /** 最近一次解析/校验失败原因，仅诊断用。来源：服务端记录（AUTO）；必填性/合法值/约束不适用。 */
    @Schema(description = "最近错误原因")
    private String lastError;

    /**
     * 最近一次成功处理的本轮请求ID。
     * <p>
     * 前端每轮生成一个 {@code request_id_wsh}，超时重发时带同一个值。命中即说明这一轮
     * 已经处理并落库过，直接回放结果，不再调模型、不再写第二条消息。
     * 来源：客户端 JSON（{@code @Size(max=64)}）；必填性：SOFT；合法值：长度 ≤64；约束：幂等键；非法处理：超长 → 400（注解生效取决于调用方 {@code @Valid}）。
     */
    @Schema(description = "最近处理的请求ID")
    private String lastRequestId;
}
