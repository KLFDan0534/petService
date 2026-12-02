package com.pet.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 信誉/口碑统计响应体。
 * <p>
 * 全部字段由服务端聚合计算生成（AUTO，StatisticsServiceImpl.java:127-235），Controller 只读；
 * 必填性、合法值、约束不适用，客户端传值被 IGNORED，不影响响应。
 * 展示风险：{@code total_tips_wsh} 是「小费条数」（long）而非金额，前端 CreditReputation.vue:133 以
 * {@code ¥${money(...)} } 当金额展示，属展示口径错误（未改代码）。
 */
@Getter
@Setter
public class ReputationStatsVO {
    /** 总评价数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总评价数")
    private long total_ratings_wsh;
    /** 平均评分。来源：服务端聚合计算（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "平均评分")
    private BigDecimal avg_rating_wsh;
    /** 总完成数。来源：服务端 COUNT 聚合（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "总完成数")
    private long total_completed_wsh;
    /** 完成率。来源：服务端聚合计算（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "完成率")
    private BigDecimal completion_rate_wsh;
    /** 投诉率。来源：服务端聚合计算（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "投诉率")
    private BigDecimal complaint_rate_wsh;
    /** 总小费数。来源：服务端 COUNT 聚合（AUTO）；语义为条数、非金额，前端误作金额展示（详见类注释）；客户端传值 IGNORED。 */
    @Schema(description = "总小费数")
    private long total_tips_wsh;
}
