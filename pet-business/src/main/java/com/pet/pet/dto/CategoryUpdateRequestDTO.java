package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 分类更新请求：管理端 PUT /api/categories/{id} 部分更新分类。
 * 使用场景：分类信息修改；Controller 使用 @Valid @RequestBody（CategoryController.java:134），但本类无校验注解，注解是否生效取决于调用方 @Valid。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at 等服务端自动字段；null 表示不更新，无法清空字段；BusinessException(String) 默认 code=500（分类不存在路径）。
 */
@Data
public class CategoryUpdateRequestDTO {
    @Schema(description = "分类名称")
    private String name_wsh;
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    @Schema(description = "排序值")
    private Integer sort_order_wsh;
}
