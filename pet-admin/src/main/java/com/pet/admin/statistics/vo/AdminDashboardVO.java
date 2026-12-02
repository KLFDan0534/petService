package com.pet.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

/**
 * 管理端总览统计响应体。
 * <p>
 * 全部字段由服务端 COUNT / 聚合计算生成（AUTO，StatisticsServiceImpl.java:127-235），Controller 只读；
 * 必填性、合法值、约束不适用，客户端传值被 IGNORED，不影响响应。
 */
@Getter
@Setter
public class AdminDashboardVO {
    /** 总用户数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总用户数")
    private int total_users_wsh;
    /** 总宠物数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总宠物数")
    private int total_pets_wsh;
    /** 总商户数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总商户数")
    private int total_merchants_wsh;
    /** 总看护者数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总看护者数")
    private int total_keepers_wsh;
    /** 总订单数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总订单数")
    private int total_orders_wsh;
    /** 总营收。来源：服务端聚合计算（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总营收")
    private BigDecimal total_revenue_wsh;
    /** 待处理订单数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "待处理订单数")
    private long pending_orders_wsh;
    /** 已完成订单数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "已完成订单数")
    private long completed_orders_wsh;
}
