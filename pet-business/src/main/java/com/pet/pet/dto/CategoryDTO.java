package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.util.List;

/**
 * 分类数据传输对象
 * 使用场景：分类列表/详情响应；由 CategoryService.toDTO 从实体逐字段组装。
 * 注意：字段均由服务端填充，客户端无法影响；未知 JSON 字段在请求侧按框架默认 IGNORED。
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Data
public class CategoryDTO {
    @Schema(description = "分类ID")
    private Long id_wsh;
    @Schema(description = "分类名称")
    private String name_wsh;
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    @Schema(description = "排序值")
    private Integer sort_order_wsh;
    @Schema(description = "子分类列表")
    private List<CategoryDTO> children;
}