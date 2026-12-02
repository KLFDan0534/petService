package com.pet.operation.entity;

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
 * 公告阅读记录实体，映射 {@code notice_read_wsh} 表，记录用户对公告的阅读/关闭行为。
 * <p>
 * 采用「有记录 = 已读」的懒加载模型：用户关闭弹窗时才插入一条记录，
 * 因此不需要独立的已读状态字段，记录存在本身即代表已读。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 阅读记录由服务端在用户实际阅读时创建，客户端不应伪造或改写。
 */
@Getter
@Setter
@TableName("notice_read_wsh")
@Schema(description = "公告阅读记录实体")
public class NoticeRead {

    /**
     * 阅读记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 已读公告ID，与 user_id 组成唯一约束（来源：01-entity.md §四）。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按用户阅读的公告写入；客户端不应指定无关公告。
     */
    @TableField(value = "notice_id_wsh")
    @Schema(description = "公告ID")
    private Long notice_id_wsh;

    /**
     * 阅读用户ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人已读。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 阅读时间。
     * 约束类型：AUTO（DB datetime DEFAULT CURRENT_TIMESTAMP，无 fill 注解，依赖数据库默认值或服务端写入）。
     * 数据来源：数据库/服务端时间；客户端不应指定。
     */
    @TableField(value = "read_at_wsh")
    @Schema(description = "阅读时间")
    private LocalDateTime read_at_wsh;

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
