package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识库文档响应体（非请求绑定）。
 * <p>
 * 全部字段由服务端从实体构造（AUTO，RagServiceImpl.java:308-310），必填性、合法值、约束不适用，
 * 客户端传值被 IGNORED，不影响响应。
 */
@Data
public class RagDocumentDTO {
    /** 文档ID。来源：服务端实体（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "文档ID")
    private Long id_wsh;
    /** 文档标题。来源：服务端实体（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "文档标题")
    private String title_wsh;
    /** 文档内容。来源：服务端实体（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "文档内容")
    private String content_wsh;
    /** 分类。来源：服务端实体（AUTO，无白名单）；合法值待确认；客户端传值 IGNORED。 */
    @Schema(description = "分类")
    private String category_wsh;
    /** 来源类型。来源：服务端实体（AUTO，无白名单）；合法值待确认；客户端传值 IGNORED。 */
    @Schema(description = "来源类型")
    private String source_type_wsh;
    /** 字数。来源：服务端计算（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "字数")
    private Integer word_count_wsh;
    /** 创建时间。来源：服务端实体（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    /** 更新时间。来源：服务端实体（AUTO）；客户端传值 IGNORED。 */
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
