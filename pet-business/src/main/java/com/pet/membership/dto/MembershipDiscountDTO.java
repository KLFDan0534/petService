package com.pet.membership.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 会员订单折扣试算结果 DTO：下单前展示会员是否可用、命中套餐与折前/折后金额。
 * 使用场景：订单结算页会员折扣试算；由 MembershipBenefitServiceImpl 服务端组装，非请求 DTO。
 * 注意：所有字段均由服务端计算，客户端无法提交或影响；未知字段处理不适用（无请求绑定）。
 */
@Getter
@Setter
@Schema(description = "会员订单折扣结果")
public class MembershipDiscountDTO {
    /** 用途：当前用户是否享有会员折扣。来源：内部组装（折扣试算）。必填：不适用（响应字段）。合法值：true/false。约束：客户端不可影响。非法处理：不适用。 */
    private Boolean eligible_wsh;
    /** 用途：命中的用户会员记录ID。来源：内部组装。必填：不适用。合法值：服务端ID或 null（无会员）。约束：客户端不可影响。非法处理：不适用。 */
    private Long membership_id_wsh;
    /** 用途：命中的套餐ID。来源：内部组装。必填：不适用。合法值：服务端ID或 null。约束：客户端不可影响。非法处理：不适用。 */
    private Long plan_id_wsh;
    /** 用途：命中套餐编码。来源：内部组装。必填：不适用。合法值：大写套餐编码或 null。约束：客户端不可影响。非法处理：不适用。 */
    private String plan_code_wsh;
    /** 用途：命中套餐名称。来源：内部组装。必填：不适用。合法值：套餐名称或 null。约束：客户端不可影响。非法处理：不适用。 */
    private String plan_name_wsh;
    /** 用途：会员等级。来源：内部组装。必填：不适用。合法值：套餐等级或 null。约束：客户端不可影响。非法处理：不适用。 */
    private Integer level_wsh;
    /** 用途：套餐折扣率，1.00 为不打折。来源：内部组装。必填：不适用。合法值：0<rate≤1。约束：客户端不可影响。非法处理：不适用。 */
    private BigDecimal discount_rate_wsh;
    /** 用途：折扣计算前的订单金额。来源：内部组装（试算入参）。必填：不适用。合法值：≥0。约束：客户端不可影响试算结果。非法处理：不适用。 */
    private BigDecimal base_amount_wsh;
    /** 用途：会员折扣减免金额。来源：内部组装（计算值）。必填：不适用。合法值：≥0。约束：客户端不可影响。非法处理：不适用。 */
    private BigDecimal membership_discount_wsh;
    /** 用途：折扣后应付金额。来源：内部组装（计算值）。必填：不适用。合法值：≥0。约束：客户端不可影响。非法处理：不适用。 */
    private BigDecimal final_amount_wsh;
    /** 用途：权益快照 JSON。来源：内部组装（套餐权益快照）。必填：不适用。合法值：合法 JSON 或 null。约束：客户端不可影响。非法处理：不适用。 */
    private String snapshot_wsh;
}
