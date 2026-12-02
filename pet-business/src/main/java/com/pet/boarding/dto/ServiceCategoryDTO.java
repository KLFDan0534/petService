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
    /**
     * 用途：分类ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187。
     */
    @Schema(description = "分类ID")
    private Long id_wsh;
    /**
     * 用途：父分类ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187。
     */
    @Schema(description = "父分类ID")
    private Long parent_id_wsh;
    /**
     * 用途：分类名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187。
     */
    @Schema(description = "分类名称")
    private String name_wsh;
    /**
     * 用途：分类编码。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187。
     */
    @Schema(description = "分类编码")
    private String code_wsh;
    /**
     * 用途：排序。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187。
     */
    @Schema(description = "排序")
    private Integer sort_order_wsh;
    /**
     * 用途：状态。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:boarding/service/impl/ServiceCategoryServiceImpl.java:182-187。
     */
    @Schema(description = "状态")
    private Integer status_wsh;
}
