package com.pet.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 钱包响应 DTO：钱包详情、列表与管理端调账结果的返回值。
 * 使用场景：用户端资产展示与管理端钱包查询；由 WalletServiceImpl.toDTO 逐字段组装，分页列表由 WalletMapper 联表 SQL 填充 username_wsh。
 * 注意：id/created_at 等来自服务端实体，客户端无法影响；未知 JSON 字段在请求侧按框架默认 IGNORED；
 * Wallet.@Version 乐观锁未装配对应拦截器，余额/冻结金额更新实际不受乐观锁保护（X-10）。
 */
@Data
public class WalletDTO {
    /** 用途：钱包主键。来源：内部组装（Wallet 实体）。必填：不适用（响应字段）。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "钱包ID")
    private Long id_wsh;
    /** 用途：钱包所属用户ID。来源：内部组装（实体）。必填：不适用。合法值：用户主键。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /** 用途：用户名（展示用）。来源：内部组装（分页查询 SQL 联 user 表；toDTO 路径未赋值，可能为 null）。必填：不适用。合法值：用户名或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "用户名")
    private String username_wsh;
    /** 用途：可用余额。来源：内部组装（实体）。必填：不适用。合法值：≥0，两位小数。约束：客户端赋值不生效；更新不受 @Version 乐观锁保护。非法处理：不适用。 */
    @Schema(description = "钱包余额")
    private BigDecimal balance_wsh;
    /** 用途：已冻结金额（提现申请等占用）。来源：内部组装（实体）。必填：不适用。合法值：≥0，且≤余额。约束：客户端赋值不生效；更新不受 @Version 乐观锁保护。非法处理：不适用。 */
    @Schema(description = "冻结金额")
    private BigDecimal frozen_amount_wsh;
    /** 用途：钱包创建时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}