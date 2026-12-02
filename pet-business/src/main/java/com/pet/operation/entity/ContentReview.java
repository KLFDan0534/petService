package com.pet.operation.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 内容审核实体，映射 {@code content_review_wsh} 表，记录用户对平台内容的举报及管理员的审核处理结果。
 * <p>
 * 审核流程：用户举报 -&gt; 状态 PENDING -&gt; 管理员审核通过(APPROVED) 或驳回(REJECTED)。
 * 审核记录包含举报人、审核人、原因和备注信息。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 审核状态与审核人由服务端审核流程写入，且当前审核写操作无前置态判断与 CAS（04-status.md §9）。
 */
@Getter
@Setter
@TableName("content_review_wsh")
@Schema(description = "内容审核实体")
public class ContentReview {

    /**
     * 审核记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 被举报内容的类型：rating（评价）/ complaint（投诉）/ chat（聊天）等，来源：DDL 列注释。
     * 约束类型：SOFT（DB varchar(50) NOT NULL，无 CHECK，未知值原样入库）。
     * 数据来源：举报时由服务端记录；客户端不应直接指定。
     */
    @TableField(value = "target_type_wsh")
    @Schema(description = "被投诉/目标对象类型")
    private String target_type_wsh;

    /**
     * 被举报内容的对象ID，与 target_type_wsh 共同定位内容。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：举报时由服务端记录；客户端不应指定无关对象。
     */
    @TableField(value = "target_id_wsh")
    @Schema(description = "被投诉/目标对象ID")
    private Long target_id_wsh;

    /**
     * 举报人用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人举报。
     */
    @TableField(value = "reporter_id_wsh")
    @Schema(description = "举报人ID")
    private Long reporter_id_wsh;

    /**
     * 举报原因。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：举报人填写并落库。
     */
    @TableField(value = "reason_wsh")
    @Schema(description = "原因")
    private String reason_wsh;

    /**
     * 审核状态：pending（待审核）/ approved（已通过）/ rejected（已驳回），
     * 来源：ReviewStatus.PENDING / APPROVED / REJECTED（04-status.md §9），DB 默认 pending。
     * 约束类型：LOGICAL——Service 使用常量写入，但审核操作无前置态判断、无 CAS，可对终态记录重复改写；DB 无 CHECK。
     * 数据来源：服务端审核流程写入；客户端不应直接指定状态。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 审核人用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端审核时按操作人写入；客户端不应指定。
     */
    @TableField(value = "reviewer_id_wsh")
    @Schema(description = "审核人ID")
    private Long reviewer_id_wsh;

    /**
     * 审核备注（如驳回理由）。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：审核人填写；举报人不应直接改写。
     */
    @TableField(value = "review_remark_wsh")
    @Schema(description = "审核备注")
    private String review_remark_wsh;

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
     * 创建时间，即举报时间。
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
