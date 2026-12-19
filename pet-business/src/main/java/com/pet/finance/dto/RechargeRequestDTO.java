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
    @Schema(description = "充值金额（必须大于 0，最多两位小数）")
    private BigDecimal amount_wsh;

    @Schema(description = "幂等请求 ID（可选，缺省由服务端生成，防止重复提交）")
    private String request_id_wsh;
}