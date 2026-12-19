package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 护理记录内容请求 DTO：既用于 PUT /api/care-records/{id}（带 @Valid，部分更新），
 * 也用于 POST /api/orders/{orderId}/timeline（履约分支，@RequestBody 未加 @Valid，注解不生效，是否生效取决于调用方 @Valid）。
 * 使用场景：护理记录编辑与履约时间线新增；两分支校验强度不同。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at 等服务端自动字段。
 */
@Data
public class CareRecordRequestDTO {
    @Schema(description = "护理类型")
    private String type_wsh;
    @Schema(description = "护理内容")
    private String content_wsh;
    @Schema(description = "图片列表（JSON数组）")
    private String images_wsh;
    @Schema(description = "护理时间")
    private LocalDateTime record_time_wsh;
}
