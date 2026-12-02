package com.pet.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 交易记录实体，映射数据库表 wallet_transaction_wsh。
 * 记录每次钱包余额或冻结金额变动的完整快照（变动前/后），
 * 包含交易类型、方向、金额、业务关联信息和幂等请求 ID。
 * 是资金审计和对账的核心数据源。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 余额快照、流水类型与幂等键均由服务端资金流程写入，客户端不应直接改写。
 *
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Getter
@Setter
@TableName("wallet_transaction_wsh")
@Schema(description = "交易记录实体")
public class Transaction {

    /**
     * 流水ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 关联钱包ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端由资金账户上下文写入；客户端不应直接指定。
     */
    @TableField(value = "wallet_id_wsh")
    @Schema(description = "钱包ID")
    private Long wallet_id_wsh;

    /**
     * 流水归属用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按资金账户归属写入；客户端不应伪装他人流水。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 流水类型：income / expense / withdraw / refund / payment / recharge / tip /
     * membership_payment / admin_adjust / coupon_subsidy* / {reason}_subsidy（来源：01-entity.md §Transaction）。
     * 约束类型：SOFT（DB varchar(32) NOT NULL，默认 income，无 CHECK）。
     * 数据来源：服务端按业务动作固定写入；客户端不应直接指定。
     */
    @TableField(value = "type_wsh")
    @Schema(description = "类型")
    private String type_wsh;

    /**
     * 本次变动的金额。
     * 约束类型：HARD（DB decimal(12,2) NOT NULL，无默认值）。
     * 数据来源：服务端根据业务金额计算写入；客户端不应直接改写。
     */
    @TableField(value = "amount_wsh")
    @Schema(description = "金额")
    private BigDecimal amount_wsh;

    /**
     * 变动前余额快照，供对账追溯。
     * 约束类型：SOFT（DB decimal(12,2)，可空，无 CHECK）。
     * 数据来源：服务端在扣减/增加前读取钱包余额写入；客户端不应传入。
     */
    @TableField(value = "balance_before_wsh")
    @Schema(description = "变动前余额")
    private BigDecimal balance_before_wsh;

    /**
     * 变动后余额快照。
     * 约束类型：SOFT（DB decimal(12,2)，可空，无 CHECK）。
     * 数据来源：服务端在变动后计算写入；客户端不应传入。
     */
    @TableField(value = "balance_after_wsh")
    @Schema(description = "变动后余额")
    private BigDecimal balance_after_wsh;

    /**
     * 变动前冻结金额快照。
     * 约束类型：SOFT（DB decimal(12,2)，可空，无 CHECK）。
     * 数据来源：服务端在变动前读取钱包冻结金额写入；客户端不应传入。
     */
    @TableField(value = "frozen_before_wsh")
    @Schema(description = "变动前冻结金额")
    private BigDecimal frozen_before_wsh;

    /**
     * 变动后冻结金额快照。
     * 约束类型：SOFT（DB decimal(12,2)，可空，无 CHECK）。
     * 数据来源：服务端在变动后计算写入；客户端不应传入。
     */
    @TableField(value = "frozen_after_wsh")
    @Schema(description = "变动后冻结金额")
    private BigDecimal frozen_after_wsh;

    /**
     * 记账方向（资金流入/流出）。DDL 未列值域，具体取值以业务代码为准，待确认。
     * 约束类型：SOFT（DB varchar(20)，可空，无 CHECK，未知值原样入库）。
     * 数据来源：服务端按交易类型派生；客户端不应直接指定。
     */
    @TableField(value = "direction_wsh")
    @Schema(description = "交易方向")
    private String direction_wsh;

    /**
     * 流水状态。权威 DDL 默认 success（来源：01-entity.md §Transaction）；
     * 其他合法取值未见权威报告列明，具体取值以业务代码为准，待确认。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：服务端写入；客户端不应直接指定。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "交易状态")
    private String status_wsh;

    /**
     * 业务类型，标识触发本流水的业务域。具体取值以业务代码为准，待确认。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端按业务动作写入；客户端不应直接指定。
     */
    @TableField(value = "business_type_wsh")
    @Schema(description = "业务类型")
    private String business_type_wsh;

    /**
     * 业务单据ID，与 business_type_wsh 配合回溯来源单据。
     * 约束类型：SOFT（DB varchar(100)，可空，无 CHECK）。
     * 数据来源：服务端按业务动作写入；客户端不应直接指定。
     */
    @TableField(value = "business_id_wsh")
    @Schema(description = "业务ID")
    private String business_id_wsh;

    /**
     * 幂等请求ID，DB 建有唯一索引（来源：01-entity.md §四），防止重复记账。
     * 约束类型：SOFT（DB varchar(120)，可空，无 CHECK；唯一性由索引保证）。
     * 数据来源：服务端按请求生成；客户端传入的值受唯一约束限制，重复会写库失败。
     */
    @TableField(value = "request_id_wsh")
    @Schema(description = "幂等请求ID")
    private String request_id_wsh;

    /**
     * 操作人用户ID，仅管理员调账时记录；普通用户流水通常为空。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端从管理员身份写入；客户端不应指定。
     */
    @TableField(value = "operator_id_wsh")
    @Schema(description = "操作人用户ID，仅管理员调账时记录")
    private Long operator_id_wsh;

    /**
     * 关联订单ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按业务上下文写入；客户端不应直接指定。
     */
    @TableField(value = "order_id_wsh")
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 流水描述备注。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：服务端按业务动作生成；客户端不应直接改写。
     */
    @TableField(value = "description_wsh")
    @Schema(description = "描述")
    private String description_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。
     * 数据来源：删除时由框架写入；业务层不应手工写，客户端不可传入（{@code @JsonIgnore}）。
     */
    @JsonIgnore
    @TableLogic
    @TableField(value = "deleted_wsh")
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
