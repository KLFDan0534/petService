package com.pet.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 提现记录响应 DTO：提现申请、列表、审核通过/驳回接口的返回值。
 * 使用场景：用户端提现进度与管理端审核；由 WithdrawalServiceImpl.toDTO 从实体逐字段组装（非 BeanUtils 拷贝）。
 * 注意：id/created_at/status 等来自服务端实体，客户端无法影响；未知 JSON 字段在请求侧按框架默认 IGNORED；
 * 提现状态为硬编码字面量、无统一常量（X-12）。
 */
@Data
public class WithdrawalDTO {
    /** 用途：提现记录主键。来源：内部组装（提现实体）。必填：不适用（响应字段）。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "提现记录ID")
    private Long id_wsh;
    /** 用途：申请人用户ID。来源：内部组装（token 用户）。必填：不适用。合法值：用户主键。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /** 用途：申请提现金额。来源：内部组装（实体）。必填：不适用。合法值：>0。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "提现金额")
    private BigDecimal amount_wsh;
    /** 用途：手续费。来源：内部组装（申请时固定为 0）。必填：不适用。合法值：≥0。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "手续费")
    private BigDecimal fee_wsh;
    /** 用途：实际到账金额。来源：内部组装（申请时等于 amount）。必填：不适用。合法值：>0。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "实际到账金额")
    private BigDecimal actual_amount_wsh;
    /** 用途：收款银行名称。来源：内部组装（申请请求原样落库）。必填：不适用。合法值：任意字符串。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "银行名称")
    private String bank_name_wsh;
    /** 用途：收款银行卡号。来源：内部组装（申请请求原样落库）。必填：不适用。合法值：任意字符串。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "银行卡号")
    private String bank_card_wsh;
    /** 用途：收款账户名称。来源：内部组装（申请请求原样落库）。必填：不适用。合法值：任意字符串。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "账户名称")
    private String account_name_wsh;
    /** 用途：提现状态。来源：内部组装（服务端固定字面量，来源：WithdrawalServiceImpl.java:103/129/151/178）。必填：不适用。合法值：pending 待审核 / approved 已通过 / rejected 已拒绝 / completed 已完成。约束：写入有前置态判断但无 CAS；客户端赋值不生效。非法处理：直连库写非法值会导致审核漏过、提现卡死。 */
    @Schema(description = "提现状态")
    private String status_wsh;
    /** 用途：审核备注。来源：内部组装（审核请求 body 中的 remark，可为 null）。必填：不适用。合法值：任意字符串或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "备注")
    private String remark_wsh;
    /** 用途：提现申请时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "申请时间")
    private LocalDateTime created_at_wsh;
}