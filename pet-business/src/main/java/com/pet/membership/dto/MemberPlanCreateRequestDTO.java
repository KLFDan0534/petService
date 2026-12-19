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
 * 会员套餐创建请求：管理端 POST /api/member-plans 新建套餐，配置编码、等级、价格、有效期、赠券模板与张数。
 * 使用场景：管理端套餐配置；Controller 使用 @Valid @RequestBody（MemberPlanController.java:155），字段注解生效。
 * 注意：未知 JSON 字段按框架默认 IGNORED；本请求 DTO 不含 id/created_at 等服务端自动字段，BeanUtils 全量拷贝不会覆盖这些字段；
 * Service 的 BusinessException(String) 默认 code=500，参数非法可能误报服务端错误（本类多数校验显式使用 400）。
 */
@Getter
@Setter
@Schema(description = "Member plan create request")
public class MemberPlanCreateRequestDTO {
    /** 约束：小写值被静默转大写后入库；非法处理：空/格式错/重复由 Service 抛 400。 */
    @NotBlank(message = "Plan code cannot be empty")
    @Schema(description = "Stable plan code")
    private String code_wsh;

    /** 约束：服务端 trim 后入库；非法处理：空白/超长由 Service 抛 400。 */
    @NotBlank(message = "Plan name cannot be empty")
    @Schema(description = "Plan name")
    private String name_wsh;

    /** 约束：无白名单；非法处理：缺/≤0 由 @Valid 或 Service 抛 400。 */
    @NotNull(message = "Plan level cannot be empty")
    @Min(value = 1, message = "Plan level must be greater than zero")
    @Schema(description = "Plan level")
    private Integer level_wsh;

    /** 约束：无上限；非法处理：缺/负由 @Valid 或 Service 抛 400。 */
    @NotNull(message = "Plan price cannot be empty")
    @DecimalMin(value = "0.00", message = "Plan price cannot be negative")
    @Schema(description = "Plan price")
    private BigDecimal price_wsh;

    /** 约束：无上限；非法处理：缺/≤0 由 @Valid 或 Service 抛 400。 */
    @NotNull(message = "Plan duration cannot be empty")
    @Min(value = 1, message = "Plan duration must be greater than zero")
    @Schema(description = "Plan duration in days")
    private Integer duration_days_wsh;

    @Schema(description = "开通或续费赠送的会员满减券模板")
    private Long coupon_template_id_wsh;
    @Schema(description = "每次成功支付赠送张数，1 或 2")
    private Integer coupon_count_wsh;

    /** 约束：null 默认 1；非法处理：非 0/1 由 Service 抛 400。 */
    @Schema(description = "0 disabled, 1 enabled")
    private Integer status_wsh;

    /** 约束：null 默认 0；非法处理：无校验，原样入库。 */
    @Schema(description = "Sort order")
    private Integer sort_order_wsh;

    /** 约束：服务端 trim，空白转 null；非法处理：无校验，原样入库。 */
    @Schema(description = "Remark")
    private String remark_wsh;
}
