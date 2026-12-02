package com.pet.membership.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Membership lifecycle event entity that records significant events
 * in a user's membership journey, such as order creation, payment,
 * activation, renewal, and cancellation. Stores event type, status,
 * operator info, and a JSON snapshot for auditing.
 * <p>映射数据库表 {@code membership_event_wsh}。注意：持久化映射只说明字段与数据库列对应，
 * 并不代表这些字段可由前端直接修改；事件类型、状态与快照由服务端生命周期流程写入，属于审计记录。</p>
 */
@Getter
@Setter
@TableName("membership_event_wsh")
@Schema(description = "会员生命周期事件")
public class MembershipEvent {

    /**
     * 事件记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    private Long id_wsh;

    /**
     * 事件所属用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按会员归属写入；客户端不应指定。
     */
    private Long user_id_wsh;

    /**
     * 关联的用户会员ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按会员身份写入。
     */
    private Long membership_id_wsh;

    /**
     * 关联的会员订单ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按触发事件的订单写入。
     */
    private Long membership_order_id_wsh;

    /**
     * 事件类型（如下单、支付、开通、续费、取消）。权威 DDL 仅注明"事件类型"，
     * 具体取值以业务代码为准，待确认。
     * 约束类型：HARD（DB varchar(50) NOT NULL，无默认值，无 CHECK）。
     * 数据来源：服务端按生命周期节点写入；客户端不应直接指定。
     */
    private String event_type_wsh;

    /**
     * 事件状态。代码固定写入 "success"（来源：MembershipOrderServiceImpl，04-status.md §11.5），
     * DB 默认 success；其余取值 UNKNOWN，具体以业务代码为准，待确认。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：服务端写入；客户端不应直接指定。
     */
    private String event_status_wsh;

    /**
     * 触发事件的操作人用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按操作身份写入；客户端不应指定。
     */
    private Long operator_id_wsh;

    /**
     * 事件说明文本。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：服务端生成；客户端不应直接改写。
     */
    private String message_wsh;

    /**
     * 事件快照 JSON，供审计追溯。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端生成；客户端不应直接构造。
     */
    private String event_snapshot_wsh;

    /**
     * 创建时间，即事件发生时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime created_at_wsh;
}
