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
 * Member plan entity representing a purchasable membership tier.
 * Each plan defines a code, name, level, price, duration, discount rate,
 * and configuration for monthly coupons and other benefits.
 * Plans can be enabled or disabled for sale via the status field.
 * <p>会员套餐实体，映射数据库表 {@code member_plan_wsh}。注意：持久化映射只说明字段与数据库列对应，
 * 并不代表这些字段可由前端直接修改；套餐配置与启用状态由管理端配置并经服务端校验后写入。</p>
 */
@Getter
@Setter
@TableName("member_plan_wsh")
@Schema(description = "会员套餐")
public class MemberPlan {

    /**
     * 套餐ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    private Long id_wsh;

    /**
     * 套餐编码，DB 建有唯一约束（来源：01-entity.md §四）。
     * 约束类型：HARD（DB varchar(50) NOT NULL，无默认值）。
     * 数据来源：管理端配置；客户端不应直接改写。
     */
    private String code_wsh;

    /**
     * 套餐展示名称。
     * 约束类型：HARD（DB varchar(100) NOT NULL，无默认值）。
     * 数据来源：管理端配置；客户端不应直接改写。
     */
    private String name_wsh;

    /**
     * 会员等级，用于区分套餐档位。
     * 约束类型：HARD（DB int NOT NULL，默认 1）。
     * 数据来源：管理端配置；客户端不应直接改写。
     */
    private Integer level_wsh;

    /**
     * 套餐售价。
     * 约束类型：HARD（DB decimal(10,2) NOT NULL，默认 0.00）。
     * 数据来源：管理端配置；客户端不应直接指定。
     */
    private BigDecimal price_wsh;

    /**
     * 套餐有效天数，决定购买后会员时长。
     * 约束类型：HARD（DB int NOT NULL，无默认值）。
     * 数据来源：管理端配置；客户端不应直接指定。
     */
    private Integer duration_days_wsh;

    /**
     * 会员订单折扣率，默认 1.00（不打折）。
     * 约束类型：HARD（DB decimal(5,2) NOT NULL，默认 1.00）。
     * 数据来源：管理端配置；客户端不应直接指定。
     */
    private BigDecimal discount_rate_wsh;

    /**
     * 每月发放的优惠券包配置 JSON，具体结构以业务代码为准，待确认。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：管理端配置；客户端不应直接构造。
     */
    private String monthly_coupon_config_wsh;

    /**
     * 套餐权益配置 JSON，具体结构以业务代码为准，待确认。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：管理端配置；客户端不应直接构造。
     */
    private String benefit_config_wsh;

    /**
     * 套餐上架状态：0=禁用、1=启用（来源：DDL 列注释与 MembershipOrderServiceImpl.PLAN_ENABLED，04-status.md §11.3）。
     * 约束类型：SOFT（DB tinyint NOT NULL，默认 1，无 CHECK）——购买校验要求 ==1，非 1 不可购买（保守失败）。
     * 数据来源：管理端切换并经服务端校验；客户端不应直接指定。
     */
    private Integer status_wsh;

    /**
     * 展示排序值。
     * 约束类型：HARD（DB int NOT NULL，默认 0）。
     * 数据来源：管理端配置；客户端不应直接指定。
     */
    private Integer sort_order_wsh;

    /**
     * 套餐备注。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：管理端填写。
     */
    private String remark_wsh;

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
