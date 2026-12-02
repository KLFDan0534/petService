package com.pet.customer.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 商家客服申请实体，映射 {@code merchant_customer_service_wsh} 表，记录用户向商家申请成为客服人员的信息。
 * <p>审核状态合法值：pending（待审核）/ approved（已通过）/ rejected（已拒绝），
 * 来源：DDL 列注释与 04-status.md §22；原注释提及的 resigned/terminated 未见权威 DDL 与状态报告支持，
 * 具体取值以业务代码为准，待确认。审批通过后用户获得 CUSTOMER_SERVICE 角色。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 审核状态、审核人与审核时间由服务端流程写入。
 */
@Getter
@Setter
@TableName("merchant_customer_service_wsh")
public class MerchantCustomerService {

    /**
     * 申请记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    private Long id_wsh;

    /**
     * 申请入驻的商家ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按申请上下文写入；客户端不应直接指定。
     */
    @TableField(value = "merchant_id_wsh")
    private Long merchant_id_wsh;

    /**
     * 申请成为客服的用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人申请。
     */
    @TableField(value = "user_id_wsh")
    private Long user_id_wsh;

    /**
     * 申请人自述说明。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：客户端申请时填写，落库后不应随意改写。
     */
    @TableField(value = "applicant_note_wsh")
    private String applicant_note_wsh;

    /**
     * 商家审核意见。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：审核人填写；申请人不应直接改写。
     */
    @TableField(value = "review_note_wsh")
    private String review_note_wsh;

    /**
     * 入驻审核状态：pending（待审核）/ approved（已通过）/ rejected（已拒绝）。
     * 来源：DDL 列注释与 04-status.md §22，DB 默认 pending。
     * 约束类型：SOFT——无公开常量类、无写入白名单证据，DB varchar(20) NOT NULL 且无 CHECK；
     * 非 approved 不进入客服池（保守失败）。
     * 数据来源：服务端审核流程写入；客户端不应直接指定。
     */
    @TableField(value = "status_wsh")
    private String status_wsh;

    /**
     * 审核人用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端审核时写入；客户端不应指定。
     */
    @TableField(value = "reviewer_id_wsh")
    private Long reviewer_id_wsh;

    /**
     * 审核时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：服务端审核时写入；客户端不应指定。
     */
    @TableField(value = "reviewed_at_wsh")
    private LocalDateTime reviewed_at_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。
     * 数据来源：删除时由框架写入；业务层不应手工写，客户端不可传入（{@code @JsonIgnore}）。
     */
    @JsonIgnore
    @TableLogic
    @TableField(value = "deleted_wsh")
    private Integer deleted_wsh;

    /**
     * 创建时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert/update 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updated_at_wsh;
}
