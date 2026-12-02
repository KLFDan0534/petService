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
 * 优惠券模板实体，映射 {@code coupon_template_wsh} 表，定义优惠券的发行规则和优惠策略。
 * <p>支持两种优惠类型：amount（固定金额减免）和 percent（折扣率减免，需配套 max_discount_amount 封顶）。
 * 可通过适用范围（scope_type_wsh）控制是平台通用还是指定商家专用。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 类型、范围与状态由服务端校验后写入，发行量等由发券流程维护。
 */
@Getter
@Setter
@TableName("coupon_template_wsh")
@Schema(description = "优惠券模板实体")
public class CouponTemplate {

    /**
     * 模板ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 券模板名称。
     * 约束类型：HARD（DB varchar(100) NOT NULL，无默认值）。
     * 数据来源：运营人员配置；客户端不应直接改写。
     */
    @Schema(description = "名称")
    private String name_wsh;

    /**
     * 优惠类型：amount（固定金额减免）/ percent（折扣率减免），来源：CouponServiceImpl 校验（01-entity.md §五）。
     * 约束类型：LOGICAL——Service 显式校验，非法值抛 BusinessException(400)；DB varchar(20) NOT NULL，无 CHECK。
     * 数据来源：运营人员配置并经服务端校验；客户端不能绕过校验写入其他值。
     */
    @Schema(description = "类型")
    private String type_wsh;

    /**
     * 使用门槛金额，订单金额达到该值才可用券。
     * 约束类型：HARD（DB decimal(10,2) NOT NULL，默认 0.00）。
     * 数据来源：运营人员配置；客户端不应直接改写。
     */
    @Schema(description = "使用门槛金额")
    private BigDecimal threshold_amount_wsh;

    /**
     * 固定减免金额（amount 类型使用）。
     * 约束类型：HARD（DB decimal(10,2) NOT NULL，默认 0.00）。
     * 数据来源：运营人员配置；客户端不应直接改写。
     */
    @Schema(description = "优惠金额")
    private BigDecimal discount_amount_wsh;

    /**
     * 折扣率（percent 类型使用）。
     * 约束类型：SOFT（DB decimal(5,2)，可空，无 CHECK）。
     * 数据来源：运营人员配置；客户端不应直接改写。
     */
    @Schema(description = "折扣率")
    private BigDecimal discount_rate_wsh;

    /**
     * 折扣金额封顶值（percent 类型使用）。
     * 约束类型：SOFT（DB decimal(10,2)，可空，无 CHECK）。
     * 数据来源：运营人员配置；客户端不应直接改写。
     */
    @Schema(description = "最大优惠金额")
    private BigDecimal max_discount_amount_wsh;

    /**
     * 计划发行总量。
     * 约束类型：SOFT（DB int，可空，无 CHECK）。
     * 数据来源：运营人员配置；客户端不应直接改写。
     */
    @Schema(description = "总发行量")
    private Integer total_quantity_wsh;

    /**
     * 已发行数量，由发券流程累加。
     * 约束类型：HARD（DB int NOT NULL，默认 0）。
     * 数据来源：服务端发券时维护；客户端不应直接指定。
     */
    @Schema(description = "已发行量")
    private Integer issued_quantity_wsh;

    /**
     * 每个用户最多可领取的张数。
     * 约束类型：HARD（DB int NOT NULL，默认 1）。
     * 数据来源：运营人员配置；客户端不应直接改写。
     */
    @Schema(description = "每人限领数量")
    private Integer per_user_limit_wsh;

    /**
     * 有效期开始时间。
     * 约束类型：HARD（DB datetime NOT NULL，无默认值）。
     * 数据来源：运营人员配置；客户端不应直接改写。
     */
    @Schema(description = "有效期开始时间")
    private LocalDateTime valid_from_wsh;

    /**
     * 有效期结束时间。
     * 约束类型：HARD（DB datetime NOT NULL，无默认值）。
     * 数据来源：运营人员配置；客户端不应直接改写。
     */
    @Schema(description = "有效期结束时间")
    private LocalDateTime valid_to_wsh;

    /**
     * 模板启用状态：1=启用、0=禁用（来源：CouponServiceImpl.STATUS_ENABLED / STATUS_DISABLED，04-status.md §18.1）。
     * 约束类型：LOGICAL——normalizeStatus() 仅允许 0/1，null 归 1，非法值抛 400；DB tinyint NOT NULL，无 CHECK。
     * 数据来源：管理端配置并经服务端校验；客户端不应直接指定。
     */
    @Schema(description = "状态")
    private Integer status_wsh;

    /**
     * 适用范围：platform（平台通用）/ merchant（指定商家专用），来源：CouponServiceImpl 校验（01-entity.md §五）。
     * 约束类型：LOGICAL——Service 显式校验，非法值抛 BusinessException(400)；DB varchar(20)，无 CHECK。
     * 数据来源：运营人员配置并经服务端校验。
     */
    @Schema(description = "适用范围类型")
    private String scope_type_wsh;

    /**
     * 商家专用券所属的商家ID；平台通用券通常为空。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：运营人员配置；客户端不应直接指定。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;

    /**
     * 创建该模板的运营/管理员用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按当前操作人写入；客户端不应指定。
     */
    @Schema(description = "创建人")
    private Long created_by_wsh;

    /**
     * 模板备注。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：运营人员填写。
     */
    @Schema(description = "备注")
    private String remark_wsh;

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
     * 创建时间。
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
