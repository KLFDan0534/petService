package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class OrderCheckoutDTO {
    @Schema(description = "首次合法接走确认的服务端时间（冻结值）")
    private LocalDateTime checkout_confirmed_at_wsh;
    @Schema(description = "订单是否已完成")
    private Boolean completed_wsh;
}
