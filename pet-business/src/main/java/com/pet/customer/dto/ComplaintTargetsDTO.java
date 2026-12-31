package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ComplaintTargetsDTO {

    @Schema(description = "可投诉的订单列表")
    private List<OrderTarget> orders_wsh;

    @Data
    public static class OrderTarget {
        @Schema(description = "订单ID")
        private Long id_wsh;
        @Schema(description = "订单号")
        private String order_no_wsh;
        @Schema(description = "订单状态")
        private String status_wsh;
        @Schema(description = "所属商家ID")
        private Long merchant_id_wsh;
        @Schema(description = "所属商家名称")
        private String merchant_name_wsh;
        @Schema(description = "寄养师ID")
        private Long keeper_id_wsh;
        @Schema(description = "寄养师名称")
        private String keeper_name_wsh;
        @Schema(description = "创建时间")
        private LocalDateTime created_at_wsh;
        @Schema(description = "服务名称，用于前端展示可读的订单标签")
        private String service_name_wsh;
        @Schema(description = "宠物名称，用于前端展示可读的订单标签")
        private String pet_name_wsh;
        @Schema(description = "服务开始日期")
        private LocalDate start_date_wsh;
        @Schema(description = "服务结束日期")
        private LocalDate end_date_wsh;
    }
}
