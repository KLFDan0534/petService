package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Getter;
import lombok.Setter;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 服务产品图片实体，表示服务产品（pet_service_wsh）结构化的有序图片集合。
 * <p>
 * 每行引用一条产品用途的文件记录（file_record_wsh），通过 sort_order_wsh 保持
 * 稳定的展示顺序，is_cover_wsh 标记唯一封面。不为空图册时必须有且仅有一张封面，
 * 同一服务不能重复引用同一文件。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * 权威 DDL 上有 (service_id_wsh, file_id_wsh) 与 (service_id_wsh, sort_order_wsh) 两个唯一约束。
 */
@Getter
@Setter
@TableName("pet_service_media_wsh")
@Schema(description = "服务产品图片实体")
public class ServiceMedia {

    /**
     * 主键：图片关联记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "图片ID")
    private Long id_wsh;

    /**
     * 服务产品ID：关联 pet_service_wsh.id_wsh，标识图片所属服务。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从服务上下文写入，客户端不应覆盖；
     * NULL 触发 1048/1364；与 file_id_wsh 组成唯一键。
     */
    @TableField(value = "service_id_wsh")
    @Schema(description = "服务产品ID")
    private Long service_id_wsh;

    /**
     * 文件记录ID：关联 file_record_wsh.id_wsh，指向实际文件。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由客户端上传后服务端回填，客户端不应直接指定；
     * NULL 触发 1048/1364；与 service_id_wsh 组成唯一键，重复引用触发唯一键冲突。
     */
    @TableField(value = "file_id_wsh")
    @Schema(description = "文件记录ID")
    private Long file_id_wsh;

    /**
     * 排序序号：图册展示顺序，约定 0..N 连续。
     * 约束：HARD（DB int NOT NULL DEFAULT '0' + UNIQUE(service_id, sort_order)）；
     * 由服务端重排后写入，客户端不应跳过服务端排序；重复序号触发唯一键冲突。
     */
    @TableField(value = "sort_order_wsh")
    @Schema(description = "排序序号(0..N 连续)")
    private Integer sort_order_wsh;

    /**
     * 是否封面：0-否 1-是，每个服务至多一张封面。
     * 约束：HARD（DB tinyint NOT NULL DEFAULT '0'，无 CHECK）；数据库可存任意整数，
     * "非空图册必须有且仅有一张封面"由 Service 判断；由服务端按图册操作写入。
     */
    @TableField(value = "is_cover_wsh")
    @Schema(description = "是否封面: 0-否 1-是")
    private Integer is_cover_wsh;

    /**
     * 创建时间：关联记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：关联记录最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
