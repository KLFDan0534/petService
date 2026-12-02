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
    /** 用途：分类展示名称。来源：客户端 JSON（可选）。必填：无校验（无 @NotBlank）。合法值：无约束，空串可写入。约束：null→不更新。非法处理：原样入库（STORED）。 */
    @Schema(description = "分类名称")
    private String name_wsh;
    /** 用途：父分类ID。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束，无父级存在性校验。约束：null→不更新。非法处理：原样入库（STORED）。 */
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    /** 用途：同级排序值。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：null→不更新。非法处理：原样入库（STORED）。 */
    @Schema(description = "排序值")
    private Integer sort_order_wsh;
}
