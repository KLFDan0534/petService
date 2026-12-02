package com.pet.operation.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 系统公告实体，映射 {@code notice_wsh} 表，支持普通公告（notice）和其他自定义类型（Banner）。
 * <p>
 * 普通公告支持多种投递方式（弹窗 popup / 通知 notification / 广播 broadcast），
 * 通过 delivery_type_wsh 字段以逗号分隔存储。可设置排序权重、图片和链接。
 * <p>ignoreUnknown：兼容 Redis 缓存中的历史 JSON（含只读别名 getter 序列化出的字段）。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 公告状态写入无值域白名单且仅管理员可达（05-cross-mapping-a.md §二），客户端不应直接指定状态。
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@TableName("notice_wsh")
@Schema(description = "公告实体")
public class Notice {

    /**
     * 公告ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 公告标题。
     * 约束类型：HARD（DB varchar(200) NOT NULL，无默认值）。
     * 数据来源：管理员配置；超长或为 NULL 被数据库拒绝。
     */
    @TableField(value = "title_wsh")
    @Schema(description = "标题")
    private String title_wsh;

    /**
     * 公告正文。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：管理员配置后落库。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 公告类型：notice（普通公告）/ banner（Banner 位），来源：DDL 列注释，默认 notice。
     * 约束类型：SOFT（DB varchar(20) NOT NULL，无 CHECK，未知值原样入库）。
     * 数据来源：管理员配置；客户端不应直接指定。
     */
    @TableField(value = "type_wsh")
    @Schema(description = "类型")
    private String type_wsh;

    /**
     * 投递方式，多个以逗号分隔：popup（弹窗）/ notification（通知）/ broadcast（广播），来源：类注释与 DDL。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：管理员配置；客户端不应直接指定。
     */
    @TableField(value = "delivery_type_wsh")
    @Schema(description = "投递方式")
    private String delivery_type_wsh;

    /**
     * 公告配图 URL。
     * 约束类型：SOFT（DB varchar(500)，可空，无 CHECK）。
     * 数据来源：管理员配置；客户端不应直接指定。
     */
    @TableField(value = "image_url_wsh")
    @Schema(description = "图片URL")
    private String image_url_wsh;

    /**
     * 公告点击跳转链接。
     * 约束类型：SOFT（DB varchar(500)，可空，无 CHECK）。
     * 数据来源：管理员配置；客户端不应直接指定。
     */
    @TableField(value = "link_url_wsh")
    @Schema(description = "链接URL")
    private String link_url_wsh;

    /**
     * 展示排序权重，值越小越靠前。
     * 约束类型：HARD（DB int NOT NULL，默认 0）。
     * 数据来源：管理员配置；客户端不应直接指定。
     */
    @TableField(value = "sort_order_wsh")
    @Schema(description = "排序")
    private Integer sort_order_wsh;

    /**
     * 发布状态：1=显示/发布、0=隐藏/草稿，来源：StatusCode.NOTICE_ACTIVE / NOTICE_DRAFT（04-status.md §23），DB 默认 1。
     * 约束类型：SOFT（DB tinyint NOT NULL，无 CHECK）——Service 原样写入请求值、无 0/1 白名单，且仅管理员接口可达；
     * 写 999 等非法值时公告不进入展示列表但数据已落库（05-cross-mapping-a.md §二）。
     * 数据来源：管理端配置；客户端不应直接指定任意状态。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "发布状态")
    private Integer status_wsh;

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
