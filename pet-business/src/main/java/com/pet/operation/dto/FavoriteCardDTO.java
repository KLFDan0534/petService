package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 收藏卡片 DTO，包含收藏目标的摘要展示信息。
 * <p>
 * 由 {@link com.pet.operation.service.FavoriteTargetResolver} 实现类组装，
 * 包含标题、描述、图片、详情链接、主要/次要信息和价格等字段。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class FavoriteCardDTO {
    /**
     * 用途：收藏记录ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "收藏记录ID")
    private Long id_wsh;
    /**
     * 用途：目标ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "目标ID")
    private Long target_id_wsh;
    /**
     * 用途：目标类型。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "目标类型")
    private String target_type_wsh;
    /**
     * 用途：目标类型标签。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "目标类型标签")
    private String target_type_label_wsh;
    /**
     * 用途：收藏时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "收藏时间")
    private LocalDateTime created_at_wsh;
    /**
     * 用途：标题。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "标题")
    private String title_wsh;
    /**
     * 用途：描述。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "描述")
    private String description_wsh;
    /**
     * 用途：图片URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "图片URL")
    private String image_url_wsh;
    /**
     * 用途：详情URL。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "详情URL")
    private String detail_url_wsh;
    /**
     * 用途：主要信息。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "主要信息")
    private String primary_info_wsh;
    /**
     * 用途：次要信息。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "次要信息")
    private String secondary_info_wsh;
    /**
     * 用途：金额。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "金额")
    private BigDecimal amount_wsh;
    /**
     * 用途：金额单位。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:208-242 + Resolver 组装。
     */
    @Schema(description = "金额单位")
    private String amount_suffix_wsh;
}
