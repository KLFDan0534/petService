package com.pet.boarding.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

/**
 * 服务分类树视图对象（面向用户端/商家端服务分类下拉与树形筛选）。
 *
 * <p>展示用途：以树形结构展示服务分类，供前端分类导航/筛选。由服务端递归组装
 * （{@code ServiceCategoryServiceImpl}，pet-business/.../boarding/service/impl/ServiceCategoryServiceImpl.java:69-84），
 * 为只读响应对象，客户端传值不生效。
 *
 * <p>字段名特别说明：{@code children} 无 {@code _wsh} 后缀，与全项目字段命名约定不符，属历史兼容保留，勿改名。
 */
@Getter
@Setter
public class ServiceCategoryTreeVO {
    /** 展示含义：分类 ID。数据来源：:71 取实体 id。计算/格式化：否。null 可能性：非 null（DB 主键）。 */
    @Schema(description = "分类ID")
    private Long id_wsh;
    /** 展示含义：父分类 ID，用于构建树；根节点为 null。数据来源：:72。计算/格式化：否。null 可能性：可为 null（根节点，:79）。 */
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    /** 展示含义：分类名称，前端展示节点文案。数据来源：:73。计算/格式化：否。null 可能性：非 null。 */
    @Schema(description = "分类名称")
    private String name_wsh;
    /** 展示含义：分类编码。数据来源：:74。计算/格式化：否。null 可能性：可 null。 */
    @Schema(description = "分类编码")
    private String code_wsh;
    /** 展示含义：同级排序序号。数据来源：:75。计算/格式化：否。null 可能性：可 null。 */
    @Schema(description = "排序序号")
    private Integer sort_order_wsh;
    /**
     * 展示含义：分类启用状态（1 启用 / 0 禁用）。
     * 数据来源：:76 取实体 status_wsh；列表查询 {@code listByParent} 仅返回 status=1（:95）。
     * 计算/格式化：否。null 可能性：非 null。
     * 状态映射：0 禁用 / 1 启用（本类原注释口径），与 statusMaps.js 无分类状态专用映射。
     */
    @Schema(description = "状态：0-禁用 1-启用")
    private Integer status_wsh;
    /**
     * 展示含义：子分类列表（递归树），无子节点时为空列表。
     * 数据来源：字段初始化 {@code new ArrayList<>()}（:25），递归 add 子节点（:78-82）。
     * 计算/格式化：是，服务端递归组装。
     * null 可能性：非 null（靠字段初始化，未显式 set）；字段名无 {@code _wsh} 后缀（历史兼容）。
     */
    @Schema(description = "子分类列表")
    private List<ServiceCategoryTreeVO> children = new ArrayList<>();
}
