package com.pet.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 钱包交易流水响应 DTO：钱包明细/交易记录查询接口的返回值。
 * 使用场景：用户端与管理员查看余额变动；由 AccountingServiceImpl.saveTransaction 从 Transaction 实体逐字段组装。
 * 注意：全部字段由服务端记账流程生成，客户端无法提交或影响；未知 JSON 字段在请求侧按框架默认 IGNORED。
 */
@Data
public class TransactionDTO {
    /** 用途：流水主键。来源：内部组装（交易实体）。必填：不适用（响应字段）。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易记录ID")
    private Long id_wsh;
    /** 用途：所属钱包ID。来源：内部组装。必填：不适用。合法值：钱包主键。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "钱包ID")
    private Long wallet_id_wsh;
    /** 用途：流水所属用户ID。来源：内部组装。必填：不适用。合法值：用户主键。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /** 用途：交易类型（业务动作）。来源：内部组装（credit/debit 入参 type，如 recharge/admin_adjust/withdraw）。必填：不适用。合法值：由调用方业务常量决定，待确认全集。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易类型")
    private String type_wsh;
    /** 用途：交易金额（出账为负值）。来源：内部组装。必填：不适用。合法值：入账为正、出账为负、设置为差额。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易金额")
    private BigDecimal amount_wsh;
    /** 用途：变动前余额快照。来源：内部组装（记账前读钱包）。必填：不适用。合法值：≥0。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易前余额")
    private BigDecimal balance_before_wsh;
    /** 用途：变动后余额快照。来源：内部组装（记账后读钱包）。必填：不适用。合法值：≥0。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易后余额")
    private BigDecimal balance_after_wsh;
    /** 用途：变动前冻结金额快照。来源：内部组装。必填：不适用。合法值：≥0。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易前冻结金额")
    private BigDecimal frozen_before_wsh;
    /** 用途：变动后冻结金额快照。来源：内部组装。必填：不适用。合法值：≥0。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易后冻结金额")
    private BigDecimal frozen_after_wsh;
    /** 用途：资金方向。来源：内部组装（来源：AccountingServiceImpl.saveTransaction 调用点）。必填：不适用。合法值：in（入账）/out（出账）/set（管理员设置）；其他值待确认。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易方向")
    private String direction_wsh;
    /** 用途：交易状态。来源：内部组装（来源：AccountingServiceImpl.java:286 固定写 "success"）。必填：不适用。合法值：success（失败操作不落流水；其他值待确认）。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易状态")
    private String status_wsh;
    /** 用途：关联业务类型。来源：内部组装（credit/debit 入参 businessType，如 wallet_recharge/wallet_admin/withdrawal）。必填：不适用。合法值：业务方传入，待确认全集。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "业务类型")
    private String business_type_wsh;
    /** 用途：关联业务记录ID（字符串）。来源：内部组装。必填：不适用。合法值：业务主键字符串或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "业务ID")
    private String business_id_wsh;
    /** 用途：幂等请求ID。来源：内部组装（credit/debit 入参 requestId）。必填：不适用。合法值：服务端/客户端提交的幂等键。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "请求ID（幂等）")
    private String request_id_wsh;
    /** 用途：关联订单ID。来源：内部组装。必填：不适用。合法值：订单主键或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "关联订单ID")
    private Long order_id_wsh;
    /** 用途：交易描述（展示用）。来源：内部组装（业务描述，含操作人等信息）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "交易描述")
    private String description_wsh;
    /** 用途：流水创建时间。来源：内部组装（实体）。必填：不适用。合法值：服务端时间。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
