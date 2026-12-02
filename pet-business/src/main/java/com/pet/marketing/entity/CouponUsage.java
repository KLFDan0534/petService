package com.pet.marketing.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 优惠券使用记录实体，映射 {@code coupon_usage_wsh} 表，记录每张优惠券被实际使用时的详细快照。
 * <p>包含关联的用户优惠券、模板、订单信息以及实际优惠金额和承担方。
 * 作为对账和审计的不可变历史记录。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 核销快照由服务端在核销时生成，客户端不应直接写入或改写。
 */
@Getter
@Setter
@TableName("coupon_usage_wsh")
@Schema(description = "优惠券使用记录实体")
public class CouponUsage {

    /**
     * 核销记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 被核销的用户优惠券ID，DB 建有唯一约束（来源：01-entity.md §四），防止一张券重复核销。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端核销时写入；客户端不应直接指定。
     */
    @Schema(description = "用户优惠券ID")
    private Long user_coupon_id_wsh;

    /**
     * 券模板ID，记录本次核销依据的优惠规则。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端由用户券派生写入。
     */
    @Schema(description = "优惠券模板ID")
    private Long template_id_wsh;

    /**
     * 使用优惠券的用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按券归属写入；客户端不应伪装他人。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 使用优惠券的订单ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按核销订单写入。
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 订单号快照，便于对账时直接展示。
     * 约束类型：HARD（DB varchar(50) NOT NULL，无默认值）。
     * 数据来源：服务端从订单派生写入。
     */
    @Schema(description = "订单号")
    private String order_no_wsh;

    /**
     * 本次实际优惠金额。
     * 约束类型：HARD（DB decimal(10,2) NOT NULL，无默认值）。
     * 数据来源：服务端按券规则计算写入；客户端不应直接指定。
     */
    @Schema(description = "优惠金额")
    private BigDecimal discount_amount_wsh;

    /**
     * 优惠成本承担方。权威 DDL 默认 platform；其他取值未见权威报告列明，具体取值以业务代码为准，待确认。
     * 约束类型：HARD（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：服务端按券归属写入；客户端不应直接指定。
     */
    @Schema(description = "承担方")
    private String funding_party_wsh;

    /**
     * 核销记录状态。权威 DDL 默认 used，写入用 CouponServiceImpl.STATUS_USED（来源：04-status.md §18.3）；
     * 其余取值 UNKNOWN，具体以业务代码为准，待确认。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：服务端核销时固定写入；客户端不应直接指定。
     */
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。
     * 数据来源：删除时由框架写入；业务层不应手工写，客户端不可传入（{@code @JsonIgnore}）。
     */
    @JsonIgnore
    @TableLogic
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间，即核销发生时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
