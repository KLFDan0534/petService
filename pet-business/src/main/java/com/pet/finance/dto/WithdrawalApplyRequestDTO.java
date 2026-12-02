package com.pet.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

/**
 * 提现申请请求 DTO：用户 POST /api/withdrawals 提交提现，服务端冻结对应余额并生成 pending 状态申请。
 * 使用场景：用户端提现；Controller 的 @RequestBody 未加 @Valid，DTO 注解（若有）不生效，是否生效取决于调用方 @Valid。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at/status 等服务端自动字段，状态固定由服务端置 pending；
 * BusinessException(String) 默认 code=500，余额不足/冻结失败等会误报服务端错误。
 */
@Getter
@Setter
public class WithdrawalApplyRequestDTO {
    /** 用途：提现金额。来源：客户端 JSON。必填：Service 校验（无校验注解，端点无 @Valid）。合法值：>0（来源：WithdrawalServiceImpl.apply）。约束：两位小数，提交后立即冻结等额余额。非法处理：空/≤0→400；余额不足→默认 code=500。 */
    @Schema(description = "提现金额")
    private BigDecimal amount_wsh;

    /** 用途：收款银行名称。来源：客户端 JSON。必填：无校验（FREE）。合法值：任意字符串。约束：无白名单、无格式校验。非法处理：原样落库（STORED）。 */
    @Schema(description = "银行名称")
    private String bank_name_wsh;

    /** 用途：收款银行卡号。来源：客户端 JSON。必填：无校验（FREE）。合法值：任意字符串。约束：无格式校验、无掩码处理。非法处理：原样落库（STORED）。 */
    @Schema(description = "银行卡号")
    private String bank_card_wsh;

    /** 用途：收款账户名称。来源：客户端 JSON。必填：无校验（FREE）。合法值：任意字符串。约束：无格式校验。非法处理：原样落库（STORED）。 */
    @Schema(description = "账户名称")
    private String account_name_wsh;
}
