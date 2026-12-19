package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 护理记录创建请求：看护者/商家/管理员 POST /api/care-records 为指定订单新增护理记录。
 * 使用场景：护理时间线手工补录；Controller 使用 @Valid @RequestBody（CareRecordController.java:150），字段注解生效（本类无校验注解）。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at/status 等服务端自动字段；BusinessException(String) 默认 code=500（记录不存在等路径会误报服务端错误）。
 */
@Data
public class CareRecordCreateRequestDTO {
    @Schema(description = "订单ID")
    private Long order_id_wsh;
    @Schema(description = "宠物ID")
    private Long pet_id_wsh;
    @Schema(description = "养护人ID")
    private Long keeper_id_wsh;
    @Schema(description = "护理类型")
    private String type_wsh;
    @Schema(description = "护理内容")
    private String content_wsh;
    @Schema(description = "图片列表（JSON数组）")
    private String images_wsh;
    @Schema(description = "护理时间")
    private LocalDateTime record_time_wsh;
}
