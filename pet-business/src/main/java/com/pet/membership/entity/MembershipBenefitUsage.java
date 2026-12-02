package com.pet.membership.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Membership benefit usage record entity.
 * Tracks the lifecycle of a benefit applied to a business order:
 * locked (reserved) -&gt; used (consumed) / released (cancelled).
 * Records the benefit type, amount, quantity, and a snapshot for auditing.
 * <p>映射数据库表 {@code membership_benefit_usage_wsh}。注意：持久化映射只说明字段与数据库列对应，
 * 并不代表这些字段可由前端直接修改；权益使用状态、幂等键与快照由服务端权益流程写入。</p>
 */
@Getter
@Setter
@TableName("membership_benefit_usage_wsh")
@Schema(description = "会员权益使用记录")
public class MembershipBenefitUsage {

    /**
     * 使用记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    private Long id_wsh;

    /**
     * 使用权益的用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按会员归属写入；客户端不应伪装他人。
     */
    private Long user_id_wsh;

    /**
     * 关联的用户会员ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按会员身份写入。
     */
    private Long membership_id_wsh;

    /**
     * 关联的套餐ID，用于回溯权益来源。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端从会员套餐派生写入。
     */
    private Long plan_id_wsh;

    /**
     * 权益类型：discount / coupon / free_service 等，来源：DDL 列注释；具体取值以业务代码为准，待确认。
     * 约束类型：HARD（DB varchar(30) NOT NULL，无默认值，无 CHECK）。
     * 数据来源：服务端按权益定义写入；客户端不应直接指定。
     */
    private String benefit_type_wsh;

    /**
     * 权益编码，标识具体权益项。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端按权益定义写入。
     */
    private String benefit_code_wsh;

    /**
     * 权益作用的业务类型（如订单）。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端按业务动作写入。
     */
    private String business_type_wsh;

    /**
     * 权益作用的业务单据ID。
     * 约束类型：SOFT（DB varchar(100)，可空，无 CHECK）。
     * 数据来源：服务端按业务动作写入。
     */
    private String business_id_wsh;

    /**
     * 权益金额。
     * 约束类型：HARD（DB decimal(10,2) NOT NULL，默认 0.00）。
     * 数据来源：服务端按权益规则计算写入；客户端不应直接指定。
     */
    private BigDecimal amount_wsh;

    /**
     * 权益使用数量。
     * 约束类型：HARD（DB int NOT NULL，默认 1）。
     * 数据来源：服务端按权益规则写入；客户端不应直接指定。
     */
    private Integer quantity_wsh;

    /**
     * 使用状态：locked（已预留）/ used（已使用）/ released（已释放），
     * 来源：DDL 列注释与类注释（04-status.md §11.4），DB 默认 used。
     * 注意：无常量类、无写入白名单证据，非法值处理 UNKNOWN，具体以业务代码为准，待确认。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：服务端权益流程写入；客户端不应直接指定。
     */
    private String usage_status_wsh;

    /**
     * 幂等请求ID，DB 建有唯一约束（来源：01-entity.md §四）。
     * 约束类型：SOFT（DB varchar(120)，可空，无 CHECK；唯一性由索引保证）。
     * 数据来源：服务端生成；客户端传入值受唯一约束限制。
     */
    private String request_id_wsh;

    /**
     * 使用时的权益快照 JSON，供审计追溯。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端生成；客户端不应直接构造。
     */
    private String usage_snapshot_wsh;

    /**
     * 使用时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端权益核销时写入；客户端不应指定。
     */
    private LocalDateTime used_at_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。
     * 数据来源：删除时由框架写入；业务层不应手工写，客户端不可传入（{@code @JsonIgnore}）。
     */
    @JsonIgnore
    @TableLogic
    private Integer deleted_wsh;

    /**
     * 创建时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime created_at_wsh;
}
