package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderCancelRequestDTO {
    @Schema(description = "待取消的订单 ID")
    @NotNull(message = "订单ID不能为空")
    private Long order_id_wsh;
}
