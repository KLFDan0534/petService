package com.pet.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 报告实体，映射 {@code ai_report_wsh} 表，记录 AI 模型生成的护理建议和寄养总结报告。
 * <p>
 * 报告类型包括：care（护理建议）、final（寄养总结）。
 * 数据同时保存到 MySQL（主存储）和 Chroma 向量数据库（辅助检索）。
 * <p>
 * 注意：权威 DDL 的 type_wsh 列注释列出 daily/final/health（来源：01-entity.md §二 P2），
 * 与上面的 care/final 描述不一致；具体取值以业务代码为准，待确认。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 报告内容、类型与关联业务 ID 由服务端生成或校验后写入。
 */
@Getter
@Setter
@TableName("ai_report_wsh")
@Schema(description = "AI报告实体")
public class AiReport {

    /**
     * 报告ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，{@code IdType.AUTO} 由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 关联订单ID，标明本报告对应的寄养订单。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端由业务上下文写入；客户端不应直接指定。
     */
    @TableField(value = "order_id_wsh")
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 关联宠物ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端由业务上下文写入；客户端不应直接指定。
     */
    @TableField(value = "pet_id_wsh")
    @Schema(description = "宠物ID")
    private Long pet_id_wsh;

    /**
     * 关联看护者ID。
     * 约束类型：HARD（DB bigint NOT NULL，无默认值）。
     * 数据来源：服务端由业务上下文写入；客户端不应直接指定。
     */
    @TableField(value = "keeper_id_wsh")
    @Schema(description = "看护者ID")
    private Long keeper_id_wsh;

    /**
     * 报告正文，由 AI 生成后落库并同步写入 Chroma 供检索。
     * 约束类型：FREE（DB text，无 CHECK，超长报 1406）。
     * 数据来源：服务端 AI 生成；客户端不应直接写入。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "内容")
    private String content_wsh;

    /**
     * 报告类型。约束类型：SOFT（DB varchar(50)，无 CHECK）。
     * DDL 注释列 daily/final/health，类注释另称 care/final（两者不一致，见类注释）；
     * 具体取值以业务代码为准，待确认。未知值原样入库。
     * 数据来源：服务端生成；客户端不应直接指定。
     */
    @TableField(value = "type_wsh")
    @Schema(description = "类型")
    private String type_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除（来源：StatusCode.DELETE_*）。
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
