package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 服务分类创建请求：管理端 POST /api/categories 新增分类。
 * 使用场景：分类目录维护；Controller 使用 @Valid @RequestBody（CategoryController.java:112），字段注解生效。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at 等服务端自动字段；CategoryService 的 BusinessException(String) 默认 code=500（如记录不存在）。
 */
@Data
public class CategoryCreateRequestDTO {
    @Schema(description = "分类名称")
    @NotBlank(message = "分类名称不能为空")
    private String name_wsh;
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    @Schema(description = "排序值")
    private Integer sort_order_wsh;
}
