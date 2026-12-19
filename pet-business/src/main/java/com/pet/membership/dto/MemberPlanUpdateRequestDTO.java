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
    @Schema(description = "Stable plan code")
    private String code_wsh;

    @Schema(description = "Plan name")
    private String name_wsh;

    @Min(value = 1, message = "Plan level must be greater than zero")
    @Schema(description = "Plan level")
    private Integer level_wsh;

    @DecimalMin(value = "0.00", message = "Plan price cannot be negative")
    @Schema(description = "Plan price")
    private BigDecimal price_wsh;

    @Min(value = 1, message = "Plan duration must be greater than zero")
    @Schema(description = "Plan duration in days")
    private Integer duration_days_wsh;

    @Schema(description = "开通或续费赠送的会员满减券模板")
    private Long coupon_template_id_wsh;
    @Schema(description = "每次成功支付赠送张数，1 或 2")
    private Integer coupon_count_wsh;

    @Schema(description = "0 disabled, 1 enabled")
    private Integer status_wsh;

    @Schema(description = "Sort order")
    private Integer sort_order_wsh;

    @Schema(description = "Remark")
    private String remark_wsh;
}
