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

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 评价实体，映射 {@code rating_wsh} 表，记录用户对商家、看护者或服务的评分与评价内容。
 * <p>评分范围为 1-5 分（来源：本类原有注释所述业务约定），支持商家或看护者对评价进行回复。
 * 同一订单或同一服务不可重复评价。本表无 status_wsh 列，评价本身不带审核状态（来源：04-status.md §9）。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 评价人、目标对象、评分与回复时间由服务端按业务上下文维护。
 */
@Getter
@Setter
@TableName("rating_wsh")
@Schema(description = "评分实体")
public class Rating {

    /**
     * 评价ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 关联订单ID（可为空表示非订单评价）。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按评价上下文写入；客户端不应直接指定。
     */
    @TableField(value = "order_id_wsh")
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 评价人用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人评价。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 被评价对象ID，与 target_type_wsh 共同确定目标。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：客户端评价时指定，服务端应校验其与订单归属一致。
     */
    @TableField(value = "target_id_wsh")
    @Schema(description = "被投诉/目标对象ID")
    private Long target_id_wsh;

    /**
     * 被评价对象类型：merchant（商家）/ keeper（看护者）/ service（服务），来源：DDL 列注释。
     * 约束类型：HARD（DB varchar(20) NOT NULL，无默认值，无 CHECK）。
     * 数据来源：客户端评价时指定并由服务端校验；数据库不强制值域。
     */
    @TableField(value = "target_type_wsh")
    @Schema(description = "被投诉/目标对象类型")
    private String target_type_wsh;

    /**
     * 评分分数，业务约定 1-5 分（来源：类注释），DB 仅 tinyint NOT NULL、无 CHECK；
     * 具体取值以业务代码为准，待确认。
     * 约束类型：HARD（DB tinyint NOT NULL，无默认值）。
     * 数据来源：客户端提交后由服务端落库；服务端应校验范围。
     */
    @TableField(value = "score_wsh")
    @Schema(description = "评分分数")
    private Integer score_wsh;

    /**
     * 评价正文。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：客户端提交后落库；落库后不应随意改写。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 评价图片 URL，多个以逗号分隔。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：客户端上传后由服务端写入地址。
     */
    @TableField(value = "images_wsh")
    @Schema(description = "图片URL(逗号分隔)")
    private String images_wsh;

    /**
     * 商家/看护者对评价的回复正文。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：被评价方回复时写入；评价人不应直接改写。
     */
    @TableField(value = "reply_wsh")
    @Schema(description = "回复内容")
    private String reply_wsh;

    /**
     * 回复时间。
     * 约束类型：SOFT（DB datetime，可空，无 CHECK）。
     * 数据来源：被评价方回复时由服务端写入；客户端不应指定。
     */
    @TableField(value = "reply_at_wsh")
    @Schema(description = "回复时间")
    private LocalDateTime reply_at_wsh;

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
}
