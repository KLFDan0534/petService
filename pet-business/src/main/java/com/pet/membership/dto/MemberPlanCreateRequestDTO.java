package com.pet.membership.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 会员套餐创建请求：管理端 POST /api/member-plans 新建套餐，配置编码、等级、价格、有效期、折扣率及权益 JSON。
 * 使用场景：管理端套餐配置；Controller 使用 @Valid @RequestBody（MemberPlanController.java:155），字段注解生效。
 * 注意：未知 JSON 字段按框架默认 IGNORED；本请求 DTO 不含 id/created_at 等服务端自动字段，BeanUtils 全量拷贝不会覆盖这些字段；
 * Service 的 BusinessException(String) 默认 code=500，参数非法可能误报服务端错误（本类多数校验显式使用 400）。
 */
@Getter
@Setter
@Schema(description = "Member plan create request")
public class MemberPlanCreateRequestDTO {
    /**
     * 用途：套餐稳定编码，用于唯一识别与下单按编码查询。来源：客户端 JSON。
     * 必填：HARD（@NotBlank，@Valid 生效）+ LOGICAL；合法值：trim 并转大写后为 2-50 位大写字母/数字/下划线，且唯一（来源：MemberPlanServiceImpl.normalizeCode/ensureCodeAvailable）。
     * 约束：小写值被静默转大写后入库；非法处理：空/格式错/重复由 Service 抛 400。
     */
    @NotBlank(message = "Plan code cannot be empty")
    @Schema(description = "Stable plan code")
    private String code_wsh;

    /**
     * 用途：套餐展示名称。来源：客户端 JSON。
     * 必填：HARD（@NotBlank，@Valid 生效）+ LOGICAL；合法值：trim 后非空且不超过 100 字符（来源：MemberPlanServiceImpl.normalizeName）。
     * 约束：服务端 trim 后入库；非法处理：空白/超长由 Service 抛 400。
     */
    @NotBlank(message = "Plan name cannot be empty")
    @Schema(description = "Plan name")
    private String name_wsh;

    /**
     * 用途：套餐等级，用于会员等级展示与折扣计算。来源：客户端 JSON。
     * 必填：HARD（@NotNull+@Min(1)，@Valid 生效）；合法值：≥1 的整数。
     * 约束：无白名单；非法处理：缺/≤0 由 @Valid 或 Service 抛 400。
     */
    @NotNull(message = "Plan level cannot be empty")
    @Min(value = 1, message = "Plan level must be greater than zero")
    @Schema(description = "Plan level")
    private Integer level_wsh;

    /**
     * 用途：套餐售价，下单时作为订单金额来源。来源：客户端 JSON。
     * 必填：HARD（@NotNull+@DecimalMin(0)，@Valid 生效）；合法值：≥0，服务端按两位小数 HALF_UP 存储（来源：MemberPlanServiceImpl.money）。
     * 约束：无上限；非法处理：缺/负由 @Valid 或 Service 抛 400。
     */
    @NotNull(message = "Plan price cannot be empty")
    @DecimalMin(value = "0.00", message = "Plan price cannot be negative")
    @Schema(description = "Plan price")
    private BigDecimal price_wsh;

    /**
     * 用途：会员有效期天数，下单时据此计算 membership_end_at。来源：客户端 JSON。
     * 必填：HARD（@NotNull+@Min(1)，@Valid 生效）；合法值：≥1 的整数，且须大于 0（来源：requireUsablePlan）。
     * 约束：无上限；非法处理：缺/≤0 由 @Valid 或 Service 抛 400。
     */
    @NotNull(message = "Plan duration cannot be empty")
    @Min(value = 1, message = "Plan duration must be greater than zero")
    @Schema(description = "Plan duration in days")
    private Integer duration_days_wsh;

    /**
     * 用途：订单折扣率，1.00 表示不打折。来源：客户端 JSON（可选）。
     * 必填：非强制（SOFT+LOGICAL）；合法值：0<rate≤1，服务端保留两位小数（来源：MemberPlanServiceImpl.normalizeRate）。
     * 约束：null 被默认置为 1.00；非法处理：越界由 Service 抛 400。
     */
    @Schema(description = "Order discount rate, 1.00 means no discount")
    private BigDecimal discount_rate_wsh;

    /**
     * 用途：每月优惠券配置 JSON。来源：客户端 JSON（可选）。
     * 必填：非强制（SOFT+LOGICAL）；合法值：合法 JSON 文本，空白视为未配置。
     * 约束：仅校验合法性，原文本入库；非法处理：非法 JSON 由 Service 抛 400。
     */
    @Schema(description = "Monthly coupon config JSON")
    private String monthly_coupon_config_wsh;

    /**
     * 用途：会员权益配置 JSON。来源：客户端 JSON（可选）。
     * 必填：非强制（SOFT+LOGICAL）；合法值：合法 JSON 文本，空白视为未配置。
     * 约束：仅校验合法性，原文本入库；非法处理：非法 JSON 由 Service 抛 400。
     */
    @Schema(description = "Benefit config JSON")
    private String benefit_config_wsh;

    /**
     * 用途：套餐启用状态。来源：客户端 JSON（可选）。
     * 必填：非强制（SOFT+LOGICAL）；合法值：0 禁用 / 1 启用（来源：MemberPlanServiceImpl STATUS_DISABLED/STATUS_ENABLED）。
     * 约束：null 默认 1；非法处理：非 0/1 由 Service 抛 400。
     */
    @Schema(description = "0 disabled, 1 enabled")
    private Integer status_wsh;

    /**
     * 用途：套餐列表排序值。来源：客户端 JSON（可选）。
     * 必填：无校验（FREE）；合法值：无约束。
     * 约束：null 默认 0；非法处理：无校验，原样入库。
     */
    @Schema(description = "Sort order")
    private Integer sort_order_wsh;

    /**
     * 用途：套餐备注。来源：客户端 JSON（可选）。
     * 必填：无校验（FREE）；合法值：无约束。
     * 约束：服务端 trim，空白转 null；非法处理：无校验，原样入库。
     */
    @Schema(description = "Remark")
    private String remark_wsh;
}
