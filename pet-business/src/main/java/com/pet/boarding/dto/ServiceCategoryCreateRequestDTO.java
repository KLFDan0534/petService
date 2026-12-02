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
    /**
     * 用途：父分类ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：null 默认 0。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126
     * 非法处理：null → 0（:122）。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126。
     */
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;

    /**
     * 用途：分类名称。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotBlank；注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126
     * 非法处理：空 → 400（E1）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126。
     */
    @Schema(description = "分类名称")
    @NotBlank(message = "分类名称不能为空")
    private String name_wsh;

    /**
     * 用途：分类编码。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotBlank；注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126
     * 非法处理：空 → 400（E1）（拒绝）。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126。
     */
    @Schema(description = "分类编码")
    @NotBlank(message = "分类编码不能为空")
    private String code_wsh;

    /**
     * 用途：排序。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：null 默认 0。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126
     * 非法处理：null → 0（:125）。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126。
     */
    @Schema(description = "排序")
    private Integer sort_order_wsh;

    /**
     * 用途：状态。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：null 默认 1；无范围校验。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126
     * 非法处理：任意 Integer 原样落库（:126）（STORED）。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:122-126。
     */
    @Schema(description = "状态")
    private Integer status_wsh;
}
