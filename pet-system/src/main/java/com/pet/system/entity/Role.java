package com.pet.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 系统角色实体，映射 {@code role_wsh} 表，用于 RBAC 权限分组（如 ADMIN、MERCHANT、CUSTOMER_SERVICE）。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 角色编码是权限判定的依据，应由管理端配置并保持稳定，客户端不应直接改写。
 */
@Getter
@Setter
@TableName("role_wsh")
@Schema(description = "角色实体")
public class Role {

    /**
     * 角色ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 角色展示名称，DB 建有唯一约束（来源：01-entity.md §四）。
     * 约束类型：HARD（DB varchar(50) NOT NULL，无默认值）。
     * 数据来源：管理端配置；客户端不应直接改写。
     */
    @TableField(value = "name_wsh")
    @Schema(description = "名称")
    private String name_wsh;

    /**
     * 角色编码（如 ADMIN），供 {@code @PreAuthorize("hasRole(...)")} 等权限判断使用，DB 建有唯一约束。
     * 约束类型：HARD（DB varchar(50) NOT NULL，无默认值）。
     * 数据来源：管理端配置并经服务端校验；客户端不应直接改写，否则会影响权限判定。
     */
    @TableField(value = "code_wsh")
    @Schema(description = "编码")
    private String code_wsh;

    /**
     * 角色说明。
     * 约束类型：FREE（DB varchar(255)，无 CHECK，超长报 1406）。
     * 数据来源：管理端填写。
     */
    @TableField(value = "description_wsh")
    @Schema(description = "描述")
    private String description_wsh;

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
