package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 智能下单方案卡片：当前会话的推荐方案（需用户确认后才落单）。
 * <p>
 * 多轮改造后不再有「方案 token」——方案归属于会话，confirm 阶段凭 {@code session_id_wsh} 下单。
 * 全部字段由服务端构造（AUTO），非请求绑定；必填性、约束不适用，客户端传值被 IGNORED。
 * 状态字符串双轨：本类 {@code status_wsh} 用小写 {@code await_confirm}/{@code collecting}/{@code failed}，
 * 与会话状态及详情/摘要中的大写 {@code COLLECTING}/{@code AWAIT_CONFIRM}/{@code CONFIRMED} 并存，消费方需兼容。
 */
@Getter
@Setter
public class AgentPlanResult {

    /** 会话ID。来源：服务端会话（AUTO），confirm 阶段凭此下单；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "会话ID（confirm 阶段凭此下单）")
    private String session_id_wsh;

    /** 本轮助手回复文本。来源：服务端生成（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "本轮助手回复文本")
    private String reply_wsh;

    /** 宠物名。来源：服务端档案（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "宠物名")
    private String pet_name_wsh;
    /** 宠物ID。来源：服务端匹配（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "宠物ID")
    private Long pet_id_wsh;

    /** 商家名。来源：服务端档案（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "商家名")
    private String merchant_name_wsh;
    /** 商家ID。来源：服务端匹配（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;

    /** 看护人名。来源：服务端档案（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "看护人名")
    private String keeper_name_wsh;
    /** 看护人ID。来源：服务端匹配（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "看护人ID")
    private Long keeper_id_wsh;

    /** 服务名。来源：服务端档案（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "服务名")
    private String service_name_wsh;
    /** 服务ID。来源：服务端匹配（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "服务ID")
    private Long service_id_wsh;

    /** 计费单位。来源：服务端强制（AUTO）；合法值：智能下单固定 {@code night}（全局另有 night/session/hour）；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "计费单位（智能下单目前仅支持按夜寄养，单位 night；全局计价单位仅 night / session / hour）")
    private String unit_wsh;

    /** 开始日期。来源：服务端解析（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "开始日期")
    private LocalDate start_date_wsh;
    /** 结束日期。来源：服务端按入住日 + 夜数计算（AUTO）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "结束日期")
    private LocalDate end_date_wsh;
    /** 预订夜数。来源：服务端解析（AUTO，历史字段名 days_wsh 语义为夜数）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "预订夜数（历史字段名 days_wsh，语义为夜数）")
    private Integer days_wsh;

    /** 每夜单价。来源：服务端报价（AUTO，展示用）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "每夜单价（展示用）")
    private BigDecimal unit_price_wsh;
    /** 预估总价。来源：服务端 {@code /api/orders/preview} 报价（AUTO，展示用），前端不自行计算；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "预估总价（展示用，由服务端 /api/orders/preview 报价给出，前端不自行计算）")
    private BigDecimal total_price_wsh;

    /** 看护人距离。来源：服务端计算（AUTO，公里）；必填性/合法值/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "看护人距离（公里）")
    private Double distance_wsh;

    /** 方案状态。来源：服务端生成（AUTO）；合法值：{@code await_confirm}/{@code collecting}/{@code failed}（小写，与会话状态大写双轨）；必填性/约束不适用；客户端传值 IGNORED。 */
    @Schema(description = "状态：await_confirm / collecting / failed")
    private String status_wsh;
    /** 提示消息。来源：UNKNOWN——全项目构造路径未赋值（待确认）；非请求绑定；客户端传值 IGNORED。 */
    @Schema(description = "提示消息")
    private String message_wsh;
    /** 下一步动作。来源：UNKNOWN——全项目构造路径未赋值（待确认）；非请求绑定；客户端传值 IGNORED。 */
    @Schema(description = "下一步动作")
    private String next_action_wsh;
    /** 是否需要用户补充输入。来源：UNKNOWN——全项目构造路径未赋值（待确认）；非请求绑定；客户端传值 IGNORED。 */
    @Schema(description = "是否需要用户补充输入")
    private Boolean requires_user_input_wsh;
    /** 执行日志。来源：UNKNOWN——全项目构造路径未赋值（待确认）；非请求绑定；客户端传值 IGNORED。 */
    @Schema(description = "执行日志")
    private List<String> logs;
}
