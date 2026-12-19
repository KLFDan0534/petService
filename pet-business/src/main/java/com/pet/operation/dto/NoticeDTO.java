package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 公告/Banner 详情响应。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>status_wsh 合法值依据 StatusCode：0=隐藏/草稿、1=显示/发布。
 */
@Data
public class NoticeDTO {
    @Schema(description = "公告ID")
    private Long id_wsh;
    @Schema(description = "公告标题")
    private String title_wsh;
    @Schema(description = "公告内容")
    private String content_wsh;
    @Schema(description = "公告类型")
    private String type_wsh;
    @Schema(description = "投递方式")
    private String delivery_type_wsh;
    @Schema(description = "图片URL")
    private String image_url_wsh;
    @Schema(description = "链接URL")
    private String link_url_wsh;
    @Schema(description = "排序值")
    private Integer sort_order_wsh;
    @Schema(description = "状态（0-草稿 1-发布）")
    private Integer status_wsh;
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}