package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 服务评论（只读展示，数据来源 rating_wsh）。
 */
@Data
@Schema(description = "服务评论")
public class ServiceCommentDTO {

    @Schema(description = "评论ID")
    private Long id_wsh;

    @Schema(description = "订单ID")
    private Long order_id_wsh;

    @Schema(description = "服务ID")
    private Long service_id_wsh;

    @Schema(description = "服务名称")
    private String service_name_wsh;

    @Schema(description = "评论人昵称")
    private String user_nickname_wsh;

    @Schema(description = "评论人头像")
    private String user_avatar_wsh;

    @Schema(description = "评分 1-5")
    private Integer score_wsh;

    @Schema(description = "评论内容")
    private String content_wsh;

    @Schema(description = "图片，逗号或 JSON 数组")
    private String images_wsh;

    @Schema(description = "商家回复")
    private String reply_wsh;

    @Schema(description = "回复时间")
    private LocalDateTime reply_at_wsh;

    @Schema(description = "评论时间")
    private LocalDateTime created_at_wsh;
}
