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

import java.time.LocalDateTime;

/**
 * User membership entity representing the current membership status of a user.
 * Tracks the active plan, validity period (started_at / expires_at), auto-renew flag,
 * source of activation, and a benefit snapshot of the plan at time of purchase.
 * <p>映射数据库表 {@code user_membership_wsh}。注意：持久化映射只说明字段与数据库列对应，
 * 并不代表这些字段可由前端直接修改；会员状态、有效期与套餐快照由服务端开通/续费流程写入。</p>
 */
@Getter
@Setter
@TableName("user_membership_wsh")
@Schema(description = "用户当前会员状态")
public class UserMembership {

    /**
     * 记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    private Long id_wsh;

    /**
     * 会员用户ID，DB 建有唯一约束（来源：01-entity.md §四），一个用户仅一条当前会员记录。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按开通用户写入；客户端不应指定他人。
     */
    private Long user_id_wsh;

    /**
     * 当前生效的套餐ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端开通/续费时写入；客户端不应直接指定。
     */
    private Long plan_id_wsh;

    /**
     * 当前套餐编码快照。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端从套餐派生写入。
     */
    private String plan_code_wsh;

    /**
     * 当前会员等级。
     * 约束类型：HARD（DB int NOT NULL，默认 0）。
     * 数据来源：服务端从套餐派生写入；客户端不应直接指定。
     */
    private Integer level_wsh;

    /**
     * 会员状态：inactive（未开通）/ active（生效中）/ expired（已过期）/ cancelled（已取消），
     * 来源：DDL 列注释（04-status.md §11.1），DB 默认 inactive。
     * 注意：只有 active 有代码写入；expired/cancelled 全项目未见赋值，疑缺到期调度任务（UNKNOWN，具体以业务代码为准）。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）——非 active 会被权益判定拒绝（保守失败）。
     * 数据来源：服务端开通/续费流程写入；客户端不应直接指定状态。
     */
    private String status_wsh;

    /**
     * 当前会员生效时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端开通时写入；客户端不应指定。
     */
    private LocalDateTime started_at_wsh;

    /**
     * 当前会员到期时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端按套餐时长计算写入；客户端不应指定。
     */
    private LocalDateTime expires_at_wsh;

    /**
     * 是否自动续费：0=否、1=是（来源：DDL 列注释与默认值）。
     * 约束类型：HARD（DB tinyint NOT NULL，默认 0）。
     * 数据来源：客户端选择并经服务端写入；客户端不应绕过校验直接改写。
     */
    private Integer auto_renew_wsh;

    /**
     * 会员来源，权威 DDL 默认 purchase（购买开通）。其他取值具体以业务代码为准，待确认。
     * 约束类型：HARD（DB varchar(30) NOT NULL，无 CHECK）。
     * 数据来源：服务端按开通渠道写入；客户端不应直接指定。
     */
    private String source_wsh;

    /**
     * 最近一次会员订单ID，用于回溯开通来源。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端从订单派生写入。
     */
    private Long last_order_id_wsh;

    /**
     * 购买时的权益快照 JSON，供权益判定与审计使用。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端从套餐生成；客户端不应直接构造。
     */
    private String benefit_snapshot_wsh;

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

    /**
     * 更新时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert/update 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updated_at_wsh;
}
