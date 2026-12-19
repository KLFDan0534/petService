package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 收藏目标类型 DTO，用于返回支持的收藏类型编码和显示名称
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 * <p>code_wsh/label_wsh 来自 FavoriteTargetType 常量表，由 FavoriteService 组装。
 */
@Data
public class FavoriteTargetTypeDTO {
    @Schema(description = "目标类型编码")
    private String code_wsh;
    @Schema(description = "目标类型名称")
    private String label_wsh;
}
