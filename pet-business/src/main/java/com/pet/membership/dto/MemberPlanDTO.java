package com.pet.membership.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员套餐响应 DTO：管理端套餐列表/详情与创建、更新、状态切换接口的返回值。
 * 使用场景：套餐配置回显；由 MemberPlanServiceImpl.toDTO 通过 BeanUtils 从 MemberPlan 实体全量拷贝。
 * 注意：id/created_at/updated_at/status 等自动字段来自服务端实体，客户端无法影响；未知 JSON 字段在请求侧按框架默认 IGNORED。
 */
@Getter
@Setter
@Schema(description = "Member plan")
public class MemberPlanDTO {
    /** 用途：套餐主键。来源：内部组装（MemberPlan 实体，BeanUtils 全量拷贝）。必填：不适用（响应字段）。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    private Long id_wsh;
    /** 用途：套餐稳定编码（大写）。来源：内部组装（MemberPlan 实体）。必填：不适用。合法值：2-50 位大写字母/数字/下划线。约束：客户端赋值不生效。非法处理：不适用。 */
    private String code_wsh;
    /** 用途：套餐名称。来源：内部组装（实体，已 trim）。必填：不适用。合法值：非空且≤100 字符。约束：客户端赋值不生效。非法处理：不适用。 */
    private String name_wsh;
    /** 用途：套餐等级。来源：内部组装（实体）。必填：不适用。合法值：≥1。约束：客户端赋值不生效。非法处理：不适用。 */
    private Integer level_wsh;
    /** 用途：套餐售价。来源：内部组装（实体）。必填：不适用。合法值：≥0，两位小数。约束：客户端赋值不生效。非法处理：不适用。 */
    private BigDecimal price_wsh;
    /** 用途：会员有效期天数。来源：内部组装（实体）。必填：不适用。合法值：>0。约束：客户端赋值不生效。非法处理：不适用。 */
    private Integer duration_days_wsh;
    /** 用途：订单折扣率，1.00 为不打折。来源：内部组装（实体，空值建套餐时置 1.00）。必填：不适用。合法值：0<rate≤1。约束：客户端赋值不生效。非法处理：不适用。 */
    private BigDecimal discount_rate_wsh;
    /** 用途：每月优惠券配置 JSON 原文。来源：内部组装（实体）。必填：不适用。合法值：合法 JSON 或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    private String monthly_coupon_config_wsh;
    /** 用途：权益配置 JSON 原文。来源：内部组装（实体）。必填：不适用。合法值：合法 JSON 或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    private String benefit_config_wsh;
    /** 用途：套餐启用状态。来源：内部组装（实体）。必填：不适用。合法值：0 禁用 / 1 启用（来源：MemberPlanServiceImpl STATUS_DISABLED/STATUS_ENABLED）。约束：客户端赋值不生效。非法处理：不适用。 */
    private Integer status_wsh;
    /** 用途：列表排序值。来源：内部组装（实体）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    private Integer sort_order_wsh;
    /** 用途：套餐备注。来源：内部组装（实体）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    private String remark_wsh;
    /** 用途：创建时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime created_at_wsh;
    /** 用途：更新时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime updated_at_wsh;
}
