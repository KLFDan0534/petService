package com.pet.membership.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 会员套餐更新请求：管理端 PUT /api/member-plans/{id} 部分更新套餐配置。
 * 使用场景：套餐信息修改；Controller 使用 @Valid @RequestBody（MemberPlanController.java:190），字段注解生效，但 @Min/@DecimalMin 仅对非 null 值生效。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at 等服务端自动字段；null 表示不更新，无法把字段清空；BusinessException(String) 默认 code=500（本类校验多为显式 400）。
 */
@Getter
@Setter
@Schema(description = "Member plan update request")
public class MemberPlanUpdateRequestDTO {
    /** 用途：套餐稳定编码。来源：客户端 JSON（可选）。必填：LOGICAL（非 null 才校验）。合法值：trim+大写后 2-50 位字母/数字/下划线且唯一。约束：非空时检查唯一性。非法处理：格式错/重复→Service 400；null→不更新。 */
    @Schema(description = "Stable plan code")
    private String code_wsh;

    /** 用途：套餐名称。来源：客户端 JSON（可选）。必填：LOGICAL。合法值：trim 后非空且≤100 字符。约束：非空时才校验。非法处理：空白/超长→400；null→不更新。 */
    @Schema(description = "Plan name")
    private String name_wsh;

    /** 用途：套餐等级。来源：客户端 JSON（可选）。必填：非强制（@Min(1) 仅约束非 null 值）。合法值：≥1。约束：null→不更新。非法处理：≤0→@Valid 400。 */
    @Min(value = 1, message = "Plan level must be greater than zero")
    @Schema(description = "Plan level")
    private Integer level_wsh;

    /** 用途：套餐售价。来源：客户端 JSON（可选）。必填：非强制（@DecimalMin(0) 仅约束非 null 值）。合法值：≥0，两位小数。约束：null→不更新。非法处理：负→@Valid 400。 */
    @DecimalMin(value = "0.00", message = "Plan price cannot be negative")
    @Schema(description = "Plan price")
    private BigDecimal price_wsh;

    /** 用途：会员有效期天数。来源：客户端 JSON（可选）。必填：非强制（@Min(1) 仅约束非 null 值）。合法值：≥1。约束：null→不更新。非法处理：≤0→@Valid 400。 */
    @Min(value = 1, message = "Plan duration must be greater than zero")
    @Schema(description = "Plan duration in days")
    private Integer duration_days_wsh;

    /** 用途：订单折扣率，1.00 为不打折。来源：客户端 JSON（可选）。必填：非强制。合法值：0<rate≤1，两位小数。约束：null→不更新。非法处理：越界→Service 400。 */
    @Schema(description = "Order discount rate, 1.00 means no discount")
    private BigDecimal discount_rate_wsh;

    /** 用途：每月优惠券配置 JSON。来源：客户端 JSON（可选）。必填：非强制。合法值：合法 JSON 文本。约束：null→不更新；空白串按非法 JSON 处理。非法处理：非法 JSON→400。 */
    @Schema(description = "Monthly coupon config JSON")
    private String monthly_coupon_config_wsh;

    /** 用途：权益配置 JSON。来源：客户端 JSON（可选）。必填：非强制。合法值：合法 JSON 文本。约束：null→不更新；空白串按非法 JSON 处理。非法处理：非法 JSON→400。 */
    @Schema(description = "Benefit config JSON")
    private String benefit_config_wsh;

    /** 用途：套餐启用状态。来源：客户端 JSON（可选）。必填：非强制。合法值：0 禁用 / 1 启用（来源：MemberPlanServiceImpl STATUS_DISABLED/STATUS_ENABLED）。约束：null→不更新。非法处理：非 0/1→400。 */
    @Schema(description = "0 disabled, 1 enabled")
    private Integer status_wsh;

    /** 用途：列表排序值。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：null→不更新。非法处理：原样入库。 */
    @Schema(description = "Sort order")
    private Integer sort_order_wsh;

    /** 用途：套餐备注。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：trim 后空白转 null；null→不更新。非法处理：原样入库。 */
    @Schema(description = "Remark")
    private String remark_wsh;
}
