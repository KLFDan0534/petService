package com.pet.boarding.dto;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 部分更新服务分类请求，null 表示不更新该字段。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class ServiceCategoryUpdateRequestDTO {
    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 覆盖（OVERWRITTEN）。 */
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 覆盖（OVERWRITTEN）。 */
    @Schema(description = "分类名称")
    private String name_wsh;
    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 覆盖（OVERWRITTEN）。 */
    @Schema(description = "分类编码")
    private String code_wsh;
    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 覆盖（OVERWRITTEN）。 */
    @Schema(description = "排序")
    private Integer sort_order_wsh;
    /** 合法值：无限制。；非法处理：null 表示不更新；仅非 null 覆盖（OVERWRITTEN）。 */
    @Schema(description = "状态")
    private Integer status_wsh;
}
