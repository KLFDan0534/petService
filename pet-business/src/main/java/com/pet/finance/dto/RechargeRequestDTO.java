package com.pet.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 充值请求 DTO
 * <p>用户发起充值，入账到钱包余额并记录充值流水。</p>
 * <p>使用场景：POST /api/wallet/recharge；该端点 @RequestBody 未加 @Valid，DTO 注解不会生效，是否生效取决于调用方 @Valid；空 body 由 Spring 转 400。</p>
 * <p>注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at/status 等服务端自动字段；
 * Service 的 BusinessException(String) 默认 code=500，余额不足/入账失败等会误报服务端错误。</p>
 *
 * @author wsh
 */
@Getter
@Setter
public class RechargeRequestDTO {
    /** 用途：充值金额。来源：客户端 JSON。必填：Service 校验（无校验注解，端点无 @Valid）。合法值：>0 且按 2 位小数入账（来源：AccountingServiceImpl.positive）。约束：null/≤0 抛 400；入账失败走 BusinessException(String) 默认 500。非法处理：拒绝。 */
    @Schema(description = "充值金额（必须大于 0，最多两位小数）")
    private BigDecimal amount_wsh;

    /** 用途：客户端幂等请求ID。来源：客户端 JSON（可选）。必填：无校验（SOFT）。合法值：非空字符串；空则由服务端生成 "recharge:userId:nanoTime"（来源：WalletController.java:78-80）。约束：含 nanoTime 的缺省键并非真正幂等（X-14）。非法处理：无拒绝；空值被覆盖。 */
    @Schema(description = "幂等请求 ID（可选，缺省由服务端生成，防止重复提交）")
    private String request_id_wsh;
}