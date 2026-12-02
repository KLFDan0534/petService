package com.pet.membership.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员订单响应 DTO：会员订单创建、我的订单列表与详情接口的返回值。
 * 使用场景：用户端订单查询；由 MembershipOrderServiceImpl.toDTO 通过 BeanUtils 从实体全量拷贝，随后按 plan_snapshot 回填快照字段。
 * 注意：id/created_at/updated_at/status 等来自服务端实体，客户端无法影响；未知 JSON 字段在请求侧按框架默认 IGNORED。
 */
@Getter
@Setter
@Schema(description = "会员订单")
public class MembershipOrderDTO {
    /** 用途：会员订单主键。来源：内部组装（订单实体）。必填：不适用（响应字段）。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    private Long id_wsh;
    /** 用途：订单号。来源：内部组装（服务端生成）。必填：不适用。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    private String order_no_wsh;
    /** 用途：下单用户ID。来源：内部组装（token 用户）。必填：不适用。合法值：登录用户ID。约束：客户端赋值不生效。非法处理：不适用。 */
    private Long user_id_wsh;
    /** 用途：购买套餐ID。来源：内部组装（服务端选定套餐）。必填：不适用。合法值：套餐主键。约束：客户端赋值不生效。非法处理：不适用。 */
    private Long plan_id_wsh;
    /** 用途：下单时套餐编码快照。来源：内部组装。必填：不适用。合法值：大写套餐编码。约束：客户端赋值不生效。非法处理：不适用。 */
    private String plan_code_wsh;
    /** 用途：套餐名称快照。来源：内部组装。必填：不适用。合法值：套餐名称。约束：客户端赋值不生效。非法处理：不适用。 */
    private String plan_name_wsh;
    /** 用途：套餐等级快照。来源：内部组装。必填：不适用。合法值：≥1。约束：客户端赋值不生效。非法处理：不适用。 */
    private Integer level_wsh;
    /** 用途：订单应付金额（套餐售价快照）。来源：内部组装。必填：不适用。合法值：≥0，两位小数。约束：客户端赋值不生效。非法处理：不适用。 */
    private BigDecimal amount_wsh;
    /** 用途：支付方式。来源：内部组装（请求值经 normalizePayMethod）。必填：不适用。合法值：balance/wechat/alipay。约束：客户端赋值不生效。非法处理：不适用。 */
    private String pay_method_wsh;
    /** 用途：订单状态。来源：内部组装（服务端流转）。必填：不适用。合法值：pending/paid/cancelled/refunded（来源：MembershipOrderServiceImpl 私有常量与白名单；refunded 无写入分支证据，待确认）。约束：查询/更新目标值有白名单（normalizeStatusOrNull），非法值 400；客户端赋值不生效。非法处理：不适用。 */
    private String status_wsh;
    /** 用途：支付完成时间。来源：内部组装。必填：不适用。合法值：服务端时间或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime paid_at_wsh;
    /** 用途：会员生效时间。来源：内部组装（下单时按用户当前会员推算）。必填：不适用。合法值：服务端计算时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime membership_start_at_wsh;
    /** 用途：会员到期时间。来源：内部组装（生效时间+套餐天数）。必填：不适用。合法值：服务端计算时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime membership_end_at_wsh;
    /** 用途：客户端幂等请求ID。来源：内部组装（请求值经 trim）。必填：不适用。合法值：≤120 字符。约束：客户端赋值不生效。非法处理：不适用。 */
    private String request_id_wsh;
    /** 用途：下单时套餐快照 JSON。来源：内部组装（toPlanSnapshot/applySnapshot）。必填：不适用。合法值：合法 JSON。约束：客户端赋值不生效。非法处理：不适用。 */
    private String plan_snapshot_wsh;
    /** 用途：订单备注。来源：内部组装（请求值 trim，空白转 null）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    private String remark_wsh;
    /** 用途：创建时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime created_at_wsh;
    /** 用途：更新时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime updated_at_wsh;
}
