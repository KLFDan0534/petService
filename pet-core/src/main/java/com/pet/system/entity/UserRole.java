package com.pet.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户角色关联实体，映射 {@code user_role_wsh} 表，表达用户与角色的多对多授权关系。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 角色授予属于权限变更，必须由管理端在受控流程中操作，客户端不能自行增删角色。
 */
@Getter
@Setter
@TableName("user_role_wsh")
@Schema(description = "用户角色关联实体")
public class UserRole {

    /**
     * 关联记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 被授权用户ID，与 role_id 组成唯一约束（来源：01-entity.md §四）。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：管理端授权时写入；客户端不应自行给自己授予角色。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 授予的角色ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：管理端授权时写入；客户端不应自行指定角色。
     */
    @TableField(value = "role_id_wsh")
    @Schema(description = "角色ID")
    private Long role_id_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。注意本列 DB 类型为 int（其余表为 tinyint，来源：01-entity.md §三）。
     * 数据来源：撤销授权时由框架写入；业务层不应手工写，客户端不可传入（{@code @JsonIgnore}）。
     */
    @JsonIgnore
    @TableLogic
    @TableField(value = "deleted_wsh")
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间，即授权时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
