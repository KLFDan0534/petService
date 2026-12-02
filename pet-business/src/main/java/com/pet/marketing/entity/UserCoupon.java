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
 * 用户优惠券实体，映射 {@code user_coupon_wsh} 表，记录发放给用户的优惠券实例。
 * <p>状态流转：available（可用）-&gt; locked（已锁定，下单时暂扣）-&gt; used（已使用）；
 * 或从 locked 回到 available（订单取消时释放），来源：CouponServiceImpl 私有常量（04-status.md §18.2）。
 * 每个优惠券实例关联一个模板，继承其优惠规则。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 券状态、锁定与核销时间由服务端券流程写入。
 */
@Getter
@Setter
@TableName("user_coupon_wsh")
@Schema(description = "用户优惠券实体")
public class UserCoupon {

    /**
     * 用户券实例ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 券模板ID，决定本券的优惠规则。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端领券时从模板派生写入；客户端不应直接指定。
     */
    @Schema(description = "优惠券模板ID")
    private Long template_id_wsh;

    /**
     * 持券用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户领券写入；客户端不应伪装他人。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 券状态：available（可用）/ locked（已锁定）/ used（已使用），
     * 来源：CouponServiceImpl.STATUS_AVAILABLE / STATUS_LOCKED / STATUS_USED（04-status.md §18.2），DB 默认 available。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）——Service 有前置态判断，但数据库不校验值域。
     * 数据来源：服务端领券、锁券与核销流程写入；客户端不应直接指定状态。
     */
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 券来源。权威 DDL 默认 claim（用户领取）；其他取值未见权威报告列明，具体取值以业务代码为准，待确认。
     * 约束类型：HARD（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：服务端按发放渠道写入；客户端不应直接指定。
     */
    @Schema(description = "来源")
    private String source_wsh;

    /**
     * 使用本券的订单ID（锁定/核销后写入）。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端下单锁券时写入；客户端不应直接指定。
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 使用本券的订单号快照。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：服务端从订单派生写入。
     */
    @Schema(description = "订单号")
    private String order_no_wsh;

    /**
     * 本券实际优惠金额。
     * 约束类型：SOFT（DB decimal(10,2)，可空，无 CHECK）。
     * 数据来源：服务端按券规则计算写入；客户端不应直接指定。
     */
    @Schema(description = "优惠金额")
    private BigDecimal discount_amount_wsh;

    /**
     * 锁券时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端下单锁券时写入；客户端不应指定。
     */
    @Schema(description = "锁定时间")
    private LocalDateTime locked_at_wsh;

    /**
     * 核销时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端核销时写入；客户端不应指定。
     */
    @Schema(description = "使用时间")
    private LocalDateTime used_at_wsh;

    /**
     * 券过期时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端按模板有效期派生写入；客户端不应指定。
     */
    @Schema(description = "过期时间")
    private LocalDateTime expire_at_wsh;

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
     * 创建时间（领券时间）。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert/update 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
