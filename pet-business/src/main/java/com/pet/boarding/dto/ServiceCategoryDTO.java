package com.pet.boarding.dto;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 服务分类响应。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ServiceCategoryDTO {
    @Schema(description = "分类ID")
    private Long id_wsh;
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    @Schema(description = "分类名称")
    private String name_wsh;
    @Schema(description = "分类编码")
    private String code_wsh;
    @Schema(description = "排序")
    private Integer sort_order_wsh;
    @Schema(description = "状态")
    private Integer status_wsh;
}
