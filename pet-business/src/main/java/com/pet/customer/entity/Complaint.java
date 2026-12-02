package com.pet.customer.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 投诉实体，映射 {@code complaint_wsh} 表，记录宠物主对商家或看护者的投诉信息。
 * <p>关联订单、目标对象（商家/看护者），包含投诉标题、内容、图片证据，
 * 以及处理状态和结果。投诉由管理员或商家进行处理。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 投诉归属、处理状态与结果由服务端按角色和流程写入。
 */
@Getter
@Setter
@TableName("complaint_wsh")
@Schema(description = "投诉实体")
public class Complaint {

    /**
     * 投诉ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 关联订单ID（可为空表示非订单相关投诉）。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按投诉上下文写入；客户端不应直接指定。
     */
    @TableField(value = "order_id_wsh")
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 所属商家ID，决定由哪个商家处理。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按目标对象派生；客户端不应直接指定。
     */
    @TableField(value = "merchant_id_wsh")
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;

    /**
     * 投诉人（宠物主）用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人投诉。
     */
    @TableField(value = "owner_id_wsh")
    @Schema(description = "宠物主用户ID")
    private Long owner_id_wsh;

    /**
     * 被投诉对象ID，与 target_type_wsh 共同确定目标。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：客户端投诉时指定，服务端应校验其与订单/商家归属一致。
     */
    @TableField(value = "target_id_wsh")
    @Schema(description = "被投诉/目标对象ID")
    private Long target_id_wsh;

    /**
     * 被投诉对象类型：merchant（商家）/ keeper（看护者），来源：DDL 列注释。
     * 约束类型：SOFT（DB varchar(20)，可空，无 CHECK，未知值原样入库）。
     * 数据来源：客户端投诉时指定，服务端应校验合法性；数据库不强制。
     */
    @TableField(value = "target_type_wsh")
    @Schema(description = "被投诉/目标对象类型")
    private String target_type_wsh;

    /**
     * 投诉标题。
     * 约束类型：SOFT（DB varchar(200)，可空，无 CHECK）。
     * 数据来源：客户端填写；服务端仅按长度落库，无业务白名单。
     */
    @TableField(value = "title_wsh")
    @Schema(description = "标题")
    private String title_wsh;

    /**
     * 投诉详情正文。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：客户端提交后落库；落库后不应由客户端随意改写。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 图片证据 URL，多个以逗号分隔。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：客户端上传后由服务端写入地址。
     */
    @TableField(value = "images_wsh")
    @Schema(description = "图片URL(逗号分隔)")
    private String images_wsh;

    /**
     * 投诉人姓名，非持久化字段（{@code @TableField(exist=false)}），不落库。
     * 约束类型：FREE（无数据库列，无约束）。字段在 Entity 中无赋值点（来源：01-entity.md §八 UNKNOWN 明细）。
     * 数据来源与去向：同名设置仅发生在 DTO/VO 层；客户端值不会写入本实体对应数据库列。
     */
    @TableField(exist = false)
    @Schema(description = "投诉人姓名")
    private String owner_name_wsh;

    /**
     * 投诉处理状态：pending（待处理）/ processing（受理中）/ resolved（已处理）/ rejected（已驳回）。
     * 来源：ComplaintServiceImpl 私有常量 STATUS_*（04-status.md §10），DB 默认 pending。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK）——Service 有终态保护与 CAS，目标值由 Controller 固定传入，
     * 但数据库层不校验值域。
     * 数据来源：服务端按处理流程写入；客户端不能直接指定任意状态。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 处理结果说明。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：内部人员处理时填写；客户端投诉方不应直接改写。
     */
    @TableField(value = "result_wsh")
    @Schema(description = "处理结果")
    private String result_wsh;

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
