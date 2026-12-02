package com.pet.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

/**
 * 商家端仪表盘统计响应体。
 * <p>
 * 全部字段由服务端 COUNT / 聚合计算生成（AUTO，StatisticsServiceImpl.java:127-235），Controller 只读；
 * 必填性、合法值、约束不适用，客户端传值被 IGNORED，不影响响应。
 */
@Getter
@Setter
public class MerchantDashboardVO {
    /** 总订单数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总订单数")
    private int total_orders_wsh;
    /** 总营收。来源：服务端聚合计算（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总营收")
    private BigDecimal total_revenue_wsh;
    /** 待处理订单数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "待处理订单数")
    private long pending_orders_wsh;
    /** 进行中订单数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "进行中订单数")
    private long active_orders_wsh;
    /** 已完成订单数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "已完成订单数")
    private long completed_orders_wsh;
    /** 当前服务中的宠物数量。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "当前服务中的宠物数量")
    private int pets_wsh;
}
