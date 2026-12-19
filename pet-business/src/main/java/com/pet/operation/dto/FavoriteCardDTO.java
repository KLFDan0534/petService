package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 收藏卡片 DTO，包含收藏目标的摘要展示信息。
 * <p>
 * 由 {@link com.pet.operation.service.FavoriteTargetResolver} 实现类组装，
 * 包含标题、描述、图片、详情链接、主要/次要信息和价格等字段。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class FavoriteCardDTO {
    @Schema(description = "收藏记录ID")
    private Long id_wsh;
    @Schema(description = "目标ID")
    private Long target_id_wsh;
    @Schema(description = "目标类型")
    private String target_type_wsh;
    @Schema(description = "目标类型标签")
    private String target_type_label_wsh;
    @Schema(description = "收藏时间")
    private LocalDateTime created_at_wsh;
    @Schema(description = "标题")
    private String title_wsh;
    @Schema(description = "描述")
    private String description_wsh;
    @Schema(description = "图片URL")
    private String image_url_wsh;
    @Schema(description = "详情URL")
    private String detail_url_wsh;
    @Schema(description = "主要信息")
    private String primary_info_wsh;
    @Schema(description = "次要信息")
    private String secondary_info_wsh;
    @Schema(description = "金额")
    private BigDecimal amount_wsh;
    @Schema(description = "金额单位")
    private String amount_suffix_wsh;
}
