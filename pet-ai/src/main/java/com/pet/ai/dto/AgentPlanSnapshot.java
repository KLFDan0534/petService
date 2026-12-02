package com.pet.ai.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 智能下单 plan 阶段产出的下单快照，随方案 token 保存在内存缓存中，
 * 供 confirm 阶段直接落单使用（不落库）。
 * <p>
 * 多轮改造后方案归属于会话：快照作为 {@code AgentSessionState.plan} 的一部分随 {@code state_json_wsh} 持久化，
 * confirm 阶段据此二次校验并落单。全部字段由服务端实体匹配/报价生成（AUTO），非 HTTP 请求绑定，
 * 必填性、合法值、约束均不适用；客户端传值不参与本快照构造。
 */
@Data
public class AgentPlanSnapshot {

    /** 宠物。宠物ID：服务端按用户意图匹配档案生成（AUTO），用于 confirm 落单；匹不到则无法确定宠物、不成单。 */
    private Long pet_id_wsh;
    /** 宠物名：服务端档案值（AUTO），展示用；无值域约束。 */
    private String pet_name_wsh;

    /** 看护人。看护人ID：服务端匹配生成（AUTO），用于 confirm 落单；不匹配则不成单。 */
    private Long keeper_id_wsh;
    /** 看护人名：服务端档案值（AUTO），展示用；无值域约束。 */
    private String keeper_name_wsh;

    /** 商家。商家ID：服务端匹配生成（AUTO），用于 confirm 落单；不匹配则不成单。 */
    private Long merchant_id_wsh;
    /** 商家名：服务端档案值（AUTO），展示用；无值域约束。 */
    private String merchant_name_wsh;
    /** 商家地址：服务端档案值（AUTO），用于接送地址展示；无值域约束。 */
    private String merchant_address_wsh;

    /** 服务。服务ID：服务端匹配生成（AUTO），用于 confirm 落单；不匹配则不成单。 */
    private Long service_id_wsh;
    /** 服务名：服务端档案值（AUTO），展示用；无值域约束。 */
    private String service_name_wsh;
    /** 计费单位：固定 {@code night}（服务端强制），非请求绑定；其他值不被接受。 */
    private String unit_wsh;

    /** 日期与天数。入住日：服务端解析并校验未过期（AUTO）；过期或不合法则无法确定方案。 */
    private LocalDate start_date_wsh;
    /** 离店日：服务端按入住日 + 夜数计算（AUTO）；无外部输入。 */
    private LocalDate end_date_wsh;
    /** 预订夜数：服务端解析（AUTO，历史字段名语义为夜数）；非法值在意图校验阶段被拒绝。 */
    private Integer days_wsh;

    /** 计价。每夜单价：服务端报价（AUTO），confirm 时二次校验；价格波动则重新报价/拒绝下单。 */
    private BigDecimal unit_price_wsh;
    /** 预估总价：服务端报价（AUTO），confirm 时二次校验；价格波动则重新报价/拒绝下单。 */
    private BigDecimal total_price_wsh;

    /** 看护人距离（公里，展示用）：服务端计算（AUTO）；无值域约束。 */
    private Double distance_wsh;

    /** 原始用户输入（写入订单备注）：服务端透传（AUTO），写入订单备注前经 HTML 转义；未转义值不会进入备注。 */
    private String user_input_wsh;
}
