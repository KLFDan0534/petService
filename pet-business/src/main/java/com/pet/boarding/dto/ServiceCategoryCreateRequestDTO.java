package com.pet.boarding.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 新建服务分类请求。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class ServiceCategoryCreateRequestDTO {
    /** 合法值：null 默认 0。；非法处理：null → 0（:122）。 */
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;

    /** 合法值：@NotBlank；注解：非空（trim 后非空白）。；非法处理：空 → 400（E1）（拒绝）。 */
    @Schema(description = "分类名称")
    @NotBlank(message = "分类名称不能为空")
    private String name_wsh;

    /** 合法值：@NotBlank；注解：非空（trim 后非空白）。；非法处理：空 → 400（E1）（拒绝）。 */
    @Schema(description = "分类编码")
    @NotBlank(message = "分类编码不能为空")
    private String code_wsh;

    /** 合法值：null 默认 0。；非法处理：null → 0（:125）。 */
    @Schema(description = "排序")
    private Integer sort_order_wsh;

    /** 合法值：null 默认 1；无范围校验。；非法处理：任意 Integer 原样落库（:126）（STORED）。 */
    @Schema(description = "状态")
    private Integer status_wsh;
}
