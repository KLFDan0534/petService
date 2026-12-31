package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class CouponTemplateCreateRequestDTO {
    @Schema(description = "优惠券名称")
    @NotBlank(message = "优惠券名称不能为空")
    private String name_wsh;
    @Schema(description = "优惠券类型")
    @NotBlank(message = "优惠券类型不能为空")
    private String type_wsh;
    @Schema(description = "使用门槛金额")
    @DecimalMin(value = "0.00", message = "使用门槛不能为负数")
    private BigDecimal threshold_amount_wsh;
    @Schema(description = "减免金额")
    private BigDecimal discount_amount_wsh;
    @Schema(description = "发放总数量")
    private Integer total_quantity_wsh;
    @Schema(description = "每人限领数量")
    private Integer per_user_limit_wsh;
    @Schema(description = "有效期开始时间")
    @NotNull(message = "生效时间不能为空")
    private LocalDateTime valid_from_wsh;
    @Schema(description = "有效期结束时间")
    @NotNull(message = "失效时间不能为空")
    private LocalDateTime valid_to_wsh;
    @Schema(description = "状态")
    private Integer status_wsh;
    @Schema(description = "适用范围类型")
    private String scope_type_wsh;
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;
    @Schema(description = "备注")
    private String remark_wsh;
}
