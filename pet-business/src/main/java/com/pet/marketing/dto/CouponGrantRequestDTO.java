package com.pet.marketing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
public class CouponGrantRequestDTO {
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    @Schema(description = "发放数量")
    private Integer quantity_wsh;
}
