package com.pet.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 钱包实体，映射数据库表 wallet_wsh。
 * 每个用户拥有唯一钱包（user_id 上有唯一约束），记录当前余额和冻结金额。
 * 余额变动必须通过 AccountingService，以保证流水审计和幂等一致性。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 余额、冻结金额与版本号由服务端资金流程维护，客户端传入的余额值不应被信任。
 *
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Getter
@Setter
@TableName("wallet_wsh")
@Schema(description = "钱包实体")
public class Wallet {

    /**
     * 钱包ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "钱包ID")
    private Long id_wsh;

    /**
     * 钱包归属用户ID，DB 建有唯一约束（来源：01-entity.md §四）。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户创建钱包；客户端不应指定他人用户ID。
     */
    @TableField(value = "user_id_wsh", insertStrategy = FieldStrategy.NOT_NULL)
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 可用余额。
     * 约束类型：HARD（DB decimal(12,2) NOT NULL，默认 0.00）。
     * 数据来源与去向：由服务端资金流程读写并同步生成流水快照；客户端不应直接赋值覆盖。
     */
    @TableField(value = "balance_wsh", insertStrategy = FieldStrategy.NOT_NULL)
    @Schema(description = "余额")
    private BigDecimal balance_wsh;

    /**
     * 冻结金额（已预留、不可用的余额部分）。
     * 约束类型：HARD（DB decimal(12,2) NOT NULL，默认 0.00）。
     * 数据来源与去向：由服务端资金流程读写并同步生成流水快照；客户端不应直接赋值覆盖。
     */
    @TableField(value = "frozen_amount_wsh", insertStrategy = FieldStrategy.NOT_NULL)
    @Schema(description = "冻结金额")
    private BigDecimal frozen_amount_wsh;

    /**
     * 乐观锁版本号（{@code @Version}）。
     * 注意：项目 MyBatisPlusConfig 只注册了分页拦截器，未注册 OptimisticLockerInnerInterceptor，
     * finance service 也无基于 version 的条件更新，故该注解当前不生效，不能据此认为并发安全
     * （来源：01-entity.md P1、05-cross-evidence.md X-10）。
     * 约束类型：AUTO（DB int，默认 0）。
     * 数据来源：由数据库默认值/服务端维护；客户端不应传入。
     */
    @Version
    @TableField(value = "version_wsh", insertStrategy = FieldStrategy.NOT_NULL)
    @Schema(description = "乐观锁版本号")
    private Integer version_wsh;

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
