package com.pet.pet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.util.List;

/**
 * 分类数据传输对象
 * 使用场景：分类列表/详情响应；由 CategoryServiceImpl.toDTO 从实体逐字段组装。
 * 注意：字段均由服务端填充，客户端无法影响；未知 JSON 字段在请求侧按框架默认 IGNORED。
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Data
public class CategoryDTO {
    /** 用途：分类主键。来源：内部组装（实体）。必填：不适用（响应字段）。合法值：服务端生成。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "分类ID")
    private Long id_wsh;
    /** 用途：分类名称。来源：内部组装（实体）。必填：不适用。合法值：非空字符串。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "分类名称")
    private String name_wsh;
    /** 用途：父分类ID，0 为顶级。来源：内部组装（实体）。必填：不适用。合法值：父ID或 0。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    /** 用途：同级排序值。来源：内部组装（实体）。必填：不适用。合法值：无约束。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "排序值")
    private Integer sort_order_wsh;
    /** 用途：子分类列表（树形结构预留）。来源：服务端组装；当前 CategoryServiceImpl 未对 children 赋值，实际返回 null（待确认是否由调用方填充）。必填：不适用。合法值：子分类列表或 null。约束：客户端赋值不生效。非法处理：不适用。 */
    @Schema(description = "子分类列表")
    private List<CategoryDTO> children;
}