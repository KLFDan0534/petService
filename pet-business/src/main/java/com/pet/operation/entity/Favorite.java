package com.pet.operation.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户收藏实体，映射 {@code favorite_wsh} 表，记录用户对平台内各类目标的收藏关系。
 * <p>
 * 支持收藏的目标类型包括服务（service）、商家（merchant）、看护人（keeper）等，
 * 每种类型有独立的解析器 {@link FavoriteTargetResolver} 来提供卡片展示信息。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 收藏关系由服务端校验目标类型后写入，用户与时间戳由服务端确定。
 */
@Getter
@Setter
@TableName("favorite_wsh")
@Schema(description = "收藏实体")
public class Favorite {

    /**
     * 收藏记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 收藏用户ID，与 target_id/target_type 组成唯一约束（来源：01-entity.md §四）。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人收藏。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 被收藏对象ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：客户端收藏时指定，服务端应校验对象存在且属于支持的类型。
     */
    @TableField(value = "target_id_wsh")
    @Schema(description = "被投诉/目标对象ID")
    private Long target_id_wsh;

    /**
     * 收藏目标类型：merchant（商家）/ keeper（看护者）/ service（服务），
     * 来源：FavoriteTargetType 常量（01-entity.md §五）。
     * 约束类型：LOGICAL——Service 通过 FavoriteTargetType.requireSupported 校验，非法值抛 BusinessException(400)；
     * DB varchar(20) NOT NULL，无 CHECK。
     * 数据来源：客户端收藏时指定并经服务端校验；不能绕过校验写入任意类型。
     */
    @TableField(value = "target_type_wsh")
    @Schema(description = "被投诉/目标对象类型")
    private String target_type_wsh;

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
     * 创建时间，即收藏时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
