package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 收藏目标类型 DTO，用于返回支持的收藏类型编码和显示名称
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>code_wsh/label_wsh 来自 FavoriteTargetType 常量表，由 FavoriteServiceImpl 组装。
 */
@Data
public class FavoriteTargetTypeDTO {
    /**
     * 用途：目标类型编码。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:155-157（code/label 来自常量表）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:155-157（code/label 来自常量表）。
     */
    @Schema(description = "目标类型编码")
    private String code_wsh;
    /**
     * 用途：目标类型名称。
     * 输入来源：服务端实体/关联表/聚合计算 → 响应（非请求绑定）。
     * 必填性：不适用（响应字段，由服务端生成/派生）。
     * 合法值：服务端生成/派生。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:155-157（code/label 来自常量表）
     * 非法处理：不适用：响应字段，客户端传值不生效。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:155-157（code/label 来自常量表）。
     */
    @Schema(description = "目标类型名称")
    private String label_wsh;
}
