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
    /** 用途：护理类型。来源：客户端 JSON（可选）。必填：无校验（SOFT）。合法值：履约分支空值默认 "note"（来源：OrderFulfillmentServiceImpl.buildCareRecord）；pet 更新分支 null 表示不更新。约束：无白名单。非法处理：未知值原样入库（STORED）。 */
    @Schema(description = "护理类型")
    private String type_wsh;
    /** 用途：护理内容。来源：客户端 JSON（可选）。必填：LOGICAL（仅履约分支要求与 images 不可同时为空）。合法值：无约束字符串。约束：pet 更新分支 null 表示不更新，无法清空。非法处理：履约分支两者皆空→400。 */
    @Schema(description = "护理内容")
    private String content_wsh;
    /** 用途：护理图片列表（JSON 数组字符串）。来源：客户端 JSON（可选）。必填：LOGICAL（履约分支要求至少 content/images 之一非空；pet 更新分支无校验）。合法值：JSON 数组字符串。约束：null 表示不更新。非法处理：履约分支两者皆空→400。 */
    @Schema(description = "图片列表（JSON数组）")
    private String images_wsh;
    /** 用途：护理发生时间。来源：客户端 JSON（可选）。必填：非强制（LOGICAL，履约分支）。合法值：履约分支须落在订单服务期内，空则取 now()；pet 更新分支 null 表示不更新。约束：无 @Valid 的履约端点仍需 Service 校验。非法处理：越界→400。 */
    @Schema(description = "护理时间")
    private LocalDateTime record_time_wsh;
}
