package com.pet.membership.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户当前会员状态响应 DTO：我的会员、会员权益判定等接口的返回值。
 * 使用场景：端上展示会员等级/剩余天数/折扣与权益；由 MembershipServiceImpl.toDTO 先 BeanUtils 全量拷贝实体，再回填套餐名、折扣率、权益快照与计算字段。
 * 注意：id/created_at/updated_at/status 等来自服务端实体，客户端无法影响；未知 JSON 字段在请求侧按框架默认 IGNORED。
 */
@Getter
@Setter
@Schema(description = "用户会员状态")
public class UserMembershipDTO {
    /** 用途：用户会员记录主键。来源：内部组装（实体）。必填：不适用（响应字段）。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    private Long id_wsh;
    /** 用途：会员所属用户ID。来源：内部组装（实体）。必填：不适用。合法值：用户主键。约束：客户端赋值不生效。非法处理：不适用。 */
    private Long user_id_wsh;
    /** 用途：当前会员套餐ID。来源：内部组装（实体）。必填：不适用。合法值：套餐主键或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    private Long plan_id_wsh;
    /** 用途：套餐编码。来源：内部组装（实体）。必填：不适用。合法值：大写编码或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    private String plan_code_wsh;
    /** 用途：套餐名称（由 plan_id 关联查询回填）。来源：内部组装（MemberPlan 查询）。必填：不适用。合法值：套餐名称或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    private String plan_name_wsh;
    /** 用途：会员等级。来源：内部组装（实体）。必填：不适用。合法值：≥1。约束：客户端赋值不生效。非法处理：不适用。 */
    private Integer level_wsh;
    /** 用途：会员状态。来源：内部组装（服务端流转）。必填：不适用。合法值：inactive/active/expired/cancelled（来源：schema.sql:702 COMMENT；expired/cancelled 全项目无写入证据，待确认）。约束：仅 active 参与权益判定；客户端赋值不生效。非法处理：非 active 按无权益处理。 */
    private String status_wsh;
    /** 用途：是否为有效会员（status=active 且未过期）。来源：内部组装（计算字段）。必填：不适用。合法值：true/false。约束：客户端赋值不生效。非法处理：不适用。 */
    private Boolean active_wsh;
    /** 用途：会员生效时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime started_at_wsh;
    /** 用途：会员到期时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime expires_at_wsh;
    /** 用途：有效会员剩余天数。来源：内部组装（按到期日计算，非 active 为 0）。必填：不适用。合法值：≥0。约束：客户端赋值不生效。非法处理：不适用。 */
    private Long remaining_days_wsh;
    /** 用途：自动续费标记。来源：内部组装（实体）。必填：不适用。合法值：待确认（无常量/白名单证据）。约束：客户端赋值不生效。非法处理：不适用。 */
    private Integer auto_renew_wsh;
    /** 用途：会员来源。来源：内部组装（实体）。必填：不适用。合法值：待确认（无常量/白名单证据）。约束：客户端赋值不生效。非法处理：不适用。 */
    private String source_wsh;
    /** 用途：最近一次会员订单ID。来源：内部组装（实体）。必填：不适用。合法值：订单主键或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    private Long last_order_id_wsh;
    /** 用途：会员折扣率（套餐关联查询回填，缺失默认 1.00）。来源：内部组装。必填：不适用。合法值：0<rate≤1。约束：客户端赋值不生效。非法处理：不适用。 */
    private BigDecimal discount_rate_wsh;
    /** 用途：权益快照 JSON（由 benefit_snapshot 回填）。来源：内部组装。必填：不适用。合法值：合法 JSON 或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    private String benefit_snapshot_wsh;
    /** 用途：创建时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime created_at_wsh;
    /** 用途：更新时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    private LocalDateTime updated_at_wsh;
}
