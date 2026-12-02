package com.pet.ai.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 知识库文档实体，映射 {@code knowledge_document_wsh} 表。
 * <p>存储 AI 客服检索的领域知识（寄养规则、退款规则、投诉规则、护理指南等），
 * AI 回复前先检索该表内容拼入提示词。</p>
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 文档内容与分类由服务端导入流程维护，ID、时间与逻辑删除标志由框架或服务端维护。
 */
@Getter
@Setter
@TableName("knowledge_document_wsh")
@Schema(description = "知识库文档实体")
public class KnowledgeDocument {

    /**
     * 文档ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入（向量表 document_embedding_wsh 以此列外键关联）。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "文档ID")
    private Long id_wsh;

    /**
     * 文档标题。
     * 约束类型：HARD（DB varchar(200) NOT NULL，无默认值）。
     * 数据来源：服务端导入知识库时写入；客户端不应直接修改。
     */
    @TableField(value = "title_wsh")
    @Schema(description = "文档标题")
    private String title_wsh;

    /**
     * 文档正文，被检索后拼入 AI 提示词。
     * 约束类型：HARD（DB text NOT NULL，无默认值，超长报 1406）。
     * 数据来源：服务端导入或解析文件后写入；客户端不应直接改写内容。
     */
    @TableField(value = "content_wsh")
    @Schema(description = "文档内容")
    private String content_wsh;

    /**
     * 知识分类。DDL 注释列 boarding/refund/complaint/care/vaccine/agreement/rule。
     * 约束类型：SOFT（DB varchar(50)，无 CHECK，未知值原样入库）。
     * 数据来源：服务端导入时标注；客户端不应直接指定。
     */
    @TableField(value = "category_wsh")
    @Schema(description = "分类: boarding/refund/complaint/care/vaccine/agreement/rule")
    private String category_wsh;

    /**
     * 原始文件类型。DDL 注释列 pdf/word/markdown/txt。
     * 约束类型：SOFT（DB varchar(20)，无 CHECK，未知值原样入库）。
     * 数据来源：服务端按上传文件解析后写入；客户端不应直接指定。
     */
    @TableField(value = "source_type_wsh")
    @Schema(description = "来源类型: pdf/word/markdown/txt")
    private String source_type_wsh;

    /**
     * 原始文件存放路径。
     * 约束类型：SOFT（DB varchar(500)，可空，无 CHECK）。
     * 数据来源：服务端导入时记录；客户端不应直接指定。
     */
    @TableField(value = "source_path_wsh")
    @Schema(description = "来源路径")
    private String source_path_wsh;

    /**
     * 文档字数统计。
     * 约束类型：HARD（DB int，默认 0）。
     * 数据来源：服务端解析文档时计算；客户端不应传入。
     */
    @TableField(value = "word_count_wsh")
    @Schema(description = "字数")
    private Integer word_count_wsh;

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
