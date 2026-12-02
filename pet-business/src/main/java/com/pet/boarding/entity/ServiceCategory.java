package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 服务分类（ServiceCategory）实体，映射 service_category_wsh 表。
 * <p>
 * 采用树形结构，支持多级分类（通过 parent_id 关联父分类）。
 * 用于对商家提供的宠物服务项目进行归类，如"洗澡"、"美容"、"寄养"等一级分类下可以设立子分类。
 * 分类有启用/禁用状态，启用的分类才能被服务项目引用。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * code_wsh 在权威 DDL 上有 UNIQUE 约束。
 *
 * @author: wsh
 */
@Getter
@Setter
@TableName("service_category_wsh")
@Schema(description = "服务分类实体")
public class ServiceCategory {
    /**
     * 主键：分类记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 父分类ID：自关联形成树形层级，null 表示顶级分类。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；由服务端写入，数据库可存任意值，
     * 层级合法性依赖 Service 判断，未发现值域校验。
     */
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;

    /**
     * 分类名称：中文展示名。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值）；由客户端业务请求提交并经 Service 写入，
     * NULL 触发 1048/1364，超长 1406。
     */
    @Schema(description = "名称")
    private String name_wsh;

    /**
     * 分类编码：全大写下划线风格的稳定代码引用，会派生到服务项目 type_wsh。
     * 约束：HARD（DB varchar(50) NOT NULL + UNIQUE，无默认值）；由服务端/管理端生成写入，
     * 客户端不应随意修改；NULL 触发 1048/1364，重复编码触发唯一键冲突。
     */
    @Schema(description = "编码")
    private String code_wsh;

    /**
     * 排序号：控制同级分类的展示顺序。
     * 约束：HARD（DB int DEFAULT '0'，无 CHECK）；由客户端业务请求提交并原样写入，
     * 数据库可存任意整数。
     */
    @TableField(value = "sort_wsh")
    @Schema(description = "排序")
    private Integer sort_order_wsh;

    /**
     * 分类启用状态：0-禁用 1-启用，仅启用分类可被服务项目引用。
     * 约束：HARD（DB tinyint NOT NULL DEFAULT '1'）+ LOGICAL（Service 按 StatusCode 判断）。
     * 合法值：0/1（来源：StatusCode.SERVICE_DISABLED/SERVICE_ENABLED）；
     * 非法值处理：数据库无 CHECK 可存任意整数，非 1 的分类不可用（保守失败）。
     */
    @Schema(description = "状态")
    private Integer status_wsh;

    /**
     * 逻辑删除标志：0-未删除 1-已删除。
     * 约束：AUTO（@TableLogic + 全局 logic-delete-field 配置，DB tinyint DEFAULT 0）；
     * 删除时由 MyBatis-Plus 自动置 1，业务层不应手工写，@JsonIgnore 不对外输出。
     */
    @JsonIgnore
    @TableLogic
    @TableField(value = "deleted_wsh")
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间：分类记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：分类记录最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
