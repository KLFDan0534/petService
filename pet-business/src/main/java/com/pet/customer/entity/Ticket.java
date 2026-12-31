package com.pet.customer.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/** 历史工单与平台投诉共用 {@code ticket_wsh}。工单只读，投诉仅管理员可审核。 */
@Getter
@Setter
@TableName("ticket_wsh")
@Schema(description = "工单与投诉")
public class Ticket {

    @TableField("kind_wsh")
    @Schema(description = "处理流程，ticket 为普通工单，complaint 为正式投诉")
    private String kind_wsh = "ticket";

    @TableField("legacy_complaint_id_wsh")
    private Long legacy_complaint_id_wsh;

    @TableField("target_id_wsh")
    private Long target_id_wsh;

    @TableField("target_type_wsh")
    private String target_type_wsh;

    @TableField("images_wsh")
    private String images_wsh;

    /** 旧投诉链接、通知、队列及接口沿用迁移前编号，表间关联始终用主键。 */
    public Long publicId() {
        return legacy_complaint_id_wsh == null ? id_wsh : legacy_complaint_id_wsh;
    }


    /**
     * 工单ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 创建工单的用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人提交。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 所属商家ID（可为空表示平台级工单）。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按工单上下文写入；客户端不应直接指定。
     */
    @TableField(value = "merchant_id_wsh")
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;

    /**
     * 关联订单ID（可为空表示非订单工单）。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按工单上下文写入；客户端不应直接指定。
     */
    @TableField(value = "order_id_wsh")
    @Schema(description = "关联订单ID")
    private Long order_id_wsh;

    /** 新投诉按投诉对象生成标题，旧记录保留原值。 */
    @TableField(value = "title_wsh")
    @Schema(description = "标题")
    private String title_wsh;

    /**
     * 工单详情正文。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：客户端提交后落库；落库后不应随意改写。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 普通工单分类，历史分类 complaint 不决定处理流程。
     */
    @TableField(value = "category_wsh")
    @Schema(description = "分类")
    private String category_wsh;

    @TableField(value = "priority_wsh")
    @Schema(description = "历史工单优先级")
    private String priority_wsh;

    /**
     * 两类共用 pending、processing、resolved，工单另有 closed，投诉另有 rejected。
     * 数据来源：服务端按处理流程写入；客户端不能直接指定任意状态。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 处理结果说明。
     * 使用 TEXT 保留历史投诉的完整结论。
     * 数据来源：内部人员处理时填写；提交方不应直接改写。
     */
    @TableField(value = "result_wsh")
    @Schema(description = "处理结果")
    private String result_wsh;

    @TableField(value = "assignee_id_wsh")
    @Schema(description = "历史工单处理人ID")
    private Long assignee_id_wsh;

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
