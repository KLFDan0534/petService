package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 服务分类创建请求：管理端 POST /api/categories 新增分类。
 * 使用场景：分类目录维护；Controller 使用 @Valid @RequestBody（CategoryController.java:112），字段注解生效。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at 等服务端自动字段；CategoryServiceImpl 的 BusinessException(String) 默认 code=500（如记录不存在）。
 */
@Data
public class CategoryCreateRequestDTO {
    /** 用途：分类展示名称。来源：客户端 JSON。必填：HARD（@NotBlank，@Valid 生效）。合法值：非空字符串。约束：无长度注解、无 Service trim。非法处理：空白→400。 */
    @Schema(description = "分类名称")
    @NotBlank(message = "分类名称不能为空")
    private String name_wsh;
    /** 用途：父分类ID，0 表示顶级。来源：客户端 JSON（可选）。必填：非强制（SOFT）。合法值：存在的父分类ID或 0。约束：空值默认 0；无父级存在性校验。非法处理：空→按顶级创建；无效父ID原样入库。 */
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    /** 用途：同级排序值。来源：客户端 JSON（可选）。必填：非强制（SOFT）。合法值：无约束。约束：空值默认 0。非法处理：空→按 0 入库。 */
    @Schema(description = "排序值")
    private Integer sort_order_wsh;
}
