package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * AI 报告生成请求体（{@code POST /api/ai-reports} 的 create 入口）。
 * <p>
 * 用途：携带订单或宠物等定位信息，触发养护建议 / 寄养报告的生成。
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO）。该端点未加 {@code @Valid}，故本类无校验注解时必填性完全取决于
 * Service 的鉴权逻辑；若将来加注解，其生效也取决于调用方是否加 {@code @Valid}。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO、不落库；服务端私有 ObjectMapper（AgentSessionStoreImpl /
 * ChromaService）与之隔离，不适用于本请求体。
 * 非法处理：越权访问 → 403，定位对象不存在 → 404；其余入参原样 STORED（无校验、无白名单）。
 * 注意：业务异常多经 {@code BusinessException(String)} 抛出，其默认 code=500 被全局处理器映射为 HTTP 500，属错误码误报。
 */
@Getter
@Setter
public class AiReportCreateRequestDTO {
    /**
     * 用途：订单ID，存在时服务端按订单鉴权。
     * 来源：客户端 JSON；必填性：无校验注解（端点未加 {@code @Valid}），Service 显式鉴权。
     * 合法值：存在且属于当前用户的订单ID；约束：按订单鉴权；非法处理：越权 → 403，订单不存在 → 404。
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 用途：宠物ID，无订单时服务端改按宠物鉴权。
     * 来源：客户端 JSON；必填性：无校验注解（端点未加 {@code @Valid}），由鉴权分支使用。
     * 合法值：属于当前用户的宠物ID；约束：仅在订单ID缺失时作为鉴权依据；非法处理：越权 → 403。
     */
    @Schema(description = "宠物ID")
    private Long pet_id_wsh;

    /**
     * 用途：寄养人ID。
     * 来源：客户端 JSON；必填性：无校验注解且 Service 未见校验；合法值：无值域白名单（待确认）。
     * 约束：无；非法处理：原样 STORED。
     */
    @Schema(description = "寄养人ID")
    private Long keeper_id_wsh;

    /**
     * 用途：报告内容。
     * 来源：客户端 JSON；必填性：无校验注解且 Service 未见校验；合法值：无约束（待确认）。
     * 约束：无长度/转义校验；非法处理：原样 STORED。
     */
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 用途：报告类型。
     * 来源：客户端 JSON；必填性：无校验注解且 Service 未见校验；合法值：无白名单（取值待确认）。
     * 约束：无；非法处理：任意字符串原样 STORED（无白名单校验，与有白名单的状态字段不同）。
     */
    @Schema(description = "类型")
    private String type_wsh;
}
