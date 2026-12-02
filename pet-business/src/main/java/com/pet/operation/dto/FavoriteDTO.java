package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 收藏记录响应。
 *
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class FavoriteDTO {
    /**
     * 用途：收藏记录ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "收藏记录ID")
    private Long id_wsh;
    /**
     * 用途：用户ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;
    /**
     * 用途：用户昵称或用户名。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "用户昵称或用户名")
    private String user_name_wsh;
    /**
     * 用途：目标ID。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "目标ID")
    private Long target_id_wsh;
    /**
     * 用途：FavoriteTargetType: merchant/keeper/service。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "目标类型")
    private String target_type_wsh;
    /**
     * 用途：收藏时间。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java（entity → DTO）。
     */
    @Schema(description = "收藏时间")
    private LocalDateTime created_at_wsh;
}