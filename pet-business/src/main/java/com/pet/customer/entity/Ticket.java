package com.pet.customer.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 工单实体，映射 {@code ticket_wsh} 表，记录用户提交的售后/客服工单信息。
 * <p>工单生命周期：pending（待处理）-&gt; processing（处理中）-&gt; resolved（已解决）-&gt; closed（已关闭），
 * 来源：TicketServiceImpl 私有常量与 04-status.md §17。支持优先级、分类、分配处理人等功能。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 工单状态转移受终态保护与 CAS 约束，处理人由服务端分配。
 */
@Getter
@Setter
@TableName("ticket_wsh")
@Schema(description = "工单实体")
public class Ticket {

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

    /**
     * 工单标题。
     * 约束类型：HARD（DB varchar(200) NOT NULL，无默认值）。
     * 数据来源：客户端提交；服务端按非空与长度约束落库。
     */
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
     * 工单分类：complaint（投诉）/ question（咨询）/ suggestion（建议）/ other（其他），来源：DDL 列注释。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：客户端提交并由服务端校验；注意前端存在两套分类映射（04-status.md §17 P2），取值口径以 DDL/后端为准。
     */
    @TableField(value = "category_wsh")
    @Schema(description = "分类")
    private String category_wsh;

    /**
     * 优先级：low / medium / high / urgent，来源：DDL 列注释，默认 medium。
     * 约束类型：HARD（DB varchar(20) NOT NULL，无 CHECK）。
     * 数据来源：客户端提交并由服务端校验；客户端不应绕过校验写入任意值。
     */
    @TableField(value = "priority_wsh")
    @Schema(description = "优先级")
    private String priority_wsh;

    /**
     * 工单状态：pending（待处理）/ processing（处理中）/ resolved（已解决）/ closed（已关闭）。
     * 来源：TicketServiceImpl 私有常量 STATUS_*（04-status.md §17），DB 默认 pending。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）——Service 有终态保护与 CAS，目标值内部固定。
     * 数据来源：服务端按处理流程写入；客户端不能直接指定任意状态。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 处理结果说明。
     * 约束类型：FREE（DB varchar(2000)，无 CHECK，超长报 1406）。
     * 数据来源：内部人员处理时填写；提交方不应直接改写。
     */
    @TableField(value = "result_wsh")
    @Schema(description = "处理结果")
    private String result_wsh;

    /**
     * 处理人用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端分配或转派时写入；客户端不应自行指定处理人。
     */
    @TableField(value = "assignee_id_wsh")
    @Schema(description = "处理人ID")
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
