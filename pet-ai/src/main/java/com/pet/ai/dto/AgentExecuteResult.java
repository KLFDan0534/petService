package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/**
 * 智能下单 confirm 阶段的执行结果（响应对象，非请求绑定）。
 * <p>
 * 全部字段由服务端生成（AUTO），必填性、合法值、约束均不适用；客户端传值被 IGNORED。
 * 状态字符串双轨：本类 {@code status} 用小写/异名字面量 {@code success}/{@code pending_payment}/{@code needs_user_input}，
 * 与会话状态及详情/摘要中的大写 {@code COLLECTING}/{@code AWAIT_CONFIRM}/{@code CONFIRMED} 并存，消费方需兼容。
 * {@link #fromMap(Map)} 是历史 Map 还原工具，直接按 key 取值，与 HTTP Jackson 绑定及服务端私有 ObjectMapper
 * （AgentSessionStoreImpl / ChromaService）均无关；main 链路未见其调用点。
 */
@Getter
@Setter
public class AgentExecuteResult {
    /** 执行状态。来源：服务端 confirm 逻辑（AUTO）；合法值：success / pending_payment / needs_user_input（小写双轨）；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "状态")
    private String status;
    /** 订单号。来源：服务端建单结果（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "订单号")
    private String orderNo;
    /** 支付号。来源：服务端支付结果（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "支付号")
    private String payNo;
    /** 已选定的寄养人。来源：仅 {@link #fromMap(Map)} 赋值（AUTO，UNKNOWN：main 链路无赋值点，取值待确认）；客户端传值 IGNORED。 */
    @Schema(description = "已选定的寄养人")
    private Object selectedKeeper;
    /** 宠物名称。来源：服务端快照（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "宠物名称")
    private String petName;
    /** 天数。来源：服务端快照（AUTO，语义为寄养夜数）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "天数")
    private Integer days;
    /** 执行日志。来源：服务端执行过程（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "日志列表")
    private List<String> logs;
    /** 当前步骤。来源：仅 {@link #fromMap(Map)} 赋值（AUTO，UNKNOWN：main 链路无赋值点，取值待确认）；客户端传值 IGNORED。 */
    @Schema(description = "当前步骤")
    private Integer currentStep;
    /** 错误信息。来源：仅 {@link #fromMap(Map)} 赋值（AUTO，UNKNOWN：main 链路无赋值点）；业务异常多经 {@code BusinessException(String)} 抛出，其默认 code=500 属错误码误报；客户端传值 IGNORED。 */
    @Schema(description = "错误信息")
    private String error;
    /** 提示消息。来源：服务端 confirm 逻辑（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "消息")
    private String message_wsh;
    /** 下一步动作。来源：服务端确定性计算（AUTO，沿用既有 next_action 取值）；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "下一步动作")
    private String next_action_wsh;
    /** 是否需要用户输入。来源：服务端判定（AUTO）；合法值：true/false；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "是否需要用户输入")
    private Boolean requires_user_input_wsh;
    /** 支付状态。来源：服务端按执行状态派生（AUTO，取 {@code paid}/{@code pending}）；前端 PaymentStatus 映射仅 pending/success/failed，缺 {@code paid} 时展示可能异常；客户端传值 IGNORED。 */
    @Schema(description = "支付状态")
    private String payment_status_wsh;

    /**
     * 业务作用：把 Map 结构的数据转换为执行结果对象，用于历史结果回放或缓存还原。
     * 业务规则：入参为 null 直接返回 null。
     * 异常情况：key 对应值的实际类型与强转类型不符时抛 ClassCastException。
     * 注意事项：key 名与字段名不完全一致，如 orderNo、payNo，修改字段名需同步此处。
     */
    public static AgentExecuteResult fromMap(Map<String, Object> map) {
        if (map == null) return null;
        AgentExecuteResult result = new AgentExecuteResult();
        result.setStatus((String) map.get("status"));
        result.setOrderNo((String) map.get("orderNo"));
        result.setPayNo((String) map.get("payNo"));
        result.setSelectedKeeper(map.get("selectedKeeper"));
        result.setPetName((String) map.get("petName"));
        result.setDays((Integer) map.get("days"));
        result.setLogs((List<String>) map.get("logs"));
        result.setCurrentStep((Integer) map.get("currentStep"));
        result.setError((String) map.get("error"));
        result.setMessage_wsh((String) map.get("message_wsh"));
        result.setNext_action_wsh((String) map.get("next_action_wsh"));
        result.setRequires_user_input_wsh((Boolean) map.get("requires_user_input_wsh"));
        result.setPayment_status_wsh((String) map.get("payment_status_wsh"));
        return result;
    }
}
