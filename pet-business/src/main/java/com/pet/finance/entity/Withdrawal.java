package com.pet.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 提现记录实体，映射数据库表 withdrawal_wsh。
 * 管理用户提现申请的完整生命周期：
 * pending（待审核）→ approved（审核通过）→ completed（已打款），
 * 或 pending → rejected（驳回）。
 * 提现时冻结用户余额，驳回时解冻，完成时从冻结区扣除。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 审核状态与金额由服务端流程写入，银行卡等敏感信息不应随普通响应下发。
 *
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Getter
@Setter
@TableName("withdrawal_wsh")
@Schema(description = "提现记录实体")
public class Withdrawal {

    /**
     * 提现记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 申请提现的用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人申请。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 申请提现金额。
     * 约束类型：HARD（DB decimal(12,2) NOT NULL，无默认值）。
     * 数据来源：客户端申请时提交，服务端应校验余额与冻结逻辑后落库。
     */
    @TableField(value = "amount_wsh")
    @Schema(description = "金额")
    private BigDecimal amount_wsh;

    /**
     * 手续费。
     * 约束类型：HARD（DB decimal(12,2) NOT NULL，默认 0.00）。
     * 数据来源：服务端按规则计算；客户端不应直接指定。
     */
    @TableField(value = "fee_wsh")
    @Schema(description = "手续费")
    private BigDecimal fee_wsh;

    /**
     * 实际到账金额（通常为申请金额扣除手续费后所得）。
     * 约束类型：SOFT（DB decimal(12,2)，可空，无 CHECK）。
     * 数据来源：服务端计算写入；客户端不应直接指定。
     */
    @TableField(value = "actual_amount_wsh")
    @Schema(description = "实际到账金额")
    private BigDecimal actual_amount_wsh;

    /**
     * 开户银行名称。
     * 约束类型：SOFT（DB varchar(100)，可空，无 CHECK）。
     * 数据来源：客户端申请时填写；属敏感信息，输出时应按需脱敏。
     */
    @TableField(value = "bank_name_wsh")
    @Schema(description = "开户银行")
    private String bank_name_wsh;

    /**
     * 银行卡号。
     * 约束类型：SOFT（DB varchar(100)，可空，无 CHECK）。
     * 数据来源：客户端申请时填写；属敏感信息，输出时应按需脱敏。
     */
    @TableField(value = "bank_card_wsh")
    @Schema(description = "银行卡号")
    private String bank_card_wsh;

    /**
     * 开户姓名（持卡人）。
     * 约束类型：SOFT（DB varchar(100)，可空，无 CHECK）。
     * 数据来源：客户端申请时填写；属敏感信息，输出时应按需脱敏。
     */
    @TableField(value = "account_name_wsh")
    @Schema(description = "开户姓名")
    private String account_name_wsh;

    /**
     * 提现审核状态：pending（待审核）/ approved（已通过）/ rejected（已拒绝）/ completed（已完成），
     * 来源：WithdrawalServiceImpl 硬编码字面量（04-status.md §16），DB 默认 pending。
     * 注意：无统一常量类，状态值硬编码（05-cross-evidence.md X-12）；写入有前置态判断但无 CAS。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：服务端审核流程写入；客户端不应直接指定状态。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 提现备注（如驳回原因）。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：内部人员填写；申请方不应直接改写。
     */
    @TableField(value = "remark_wsh")
    @Schema(description = "备注")
    private String remark_wsh;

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

    /**
     * 更新时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert/update 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
