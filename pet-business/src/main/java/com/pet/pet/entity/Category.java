package com.pet.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 宠物分类实体，映射数据库表 category_wsh。
 * 支持多级树形分类结构（通过 parent_id 自关联），
 * 用于对宠物服务项目进行层级归类，sort_order 控制同级展示顺序。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 *
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Getter
@Setter
@TableName("category_wsh")
@Schema(description = "宠物分类实体")
public class Category {
    /**
     * 主键：分类记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 分类名称：层级节点展示名。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值；Java @NotBlank 在 DTO 上 @Valid 时返回 400）；
     * 由客户端业务请求提交并经 Service 写入；NULL 触发 1048/1364，超长 1406。
     */
    @NotBlank(message = "分类名称不能为空")
    @TableField(value = "name_wsh")
    @Schema(description = "名称")
    private String name_wsh;

    /**
     * 父分类ID：自关联形成树形层级，约定 0 表示一级分类。
     * 约束：HARD（DB bigint NOT NULL DEFAULT '0'，无 CHECK）；由客户端业务请求提交并原样写入，
     * 数据库可存任意 bigint，层级有效性依赖 Service 判断。
     */
    @TableField(value = "parent_id_wsh")
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;

    /**
     * 排序号：控制同级分类展示顺序。
     * 约束：HARD（DB int NOT NULL DEFAULT '0'，无 CHECK）；由客户端业务请求提交并原样写入，
     * 数据库可存任意整数。
     */
    @TableField(value = "sort_order_wsh")
    @Schema(description = "排序")
    private Integer sort_order_wsh;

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
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：分类记录最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
