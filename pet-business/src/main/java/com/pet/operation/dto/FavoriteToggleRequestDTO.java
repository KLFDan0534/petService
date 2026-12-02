package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 收藏/取消收藏切换请求，目标类型经白名单校验。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 * <p>target_type_wsh 白名单来源：FavoriteTargetType.requireSupported（merchant/keeper/service）。
 */
@Getter
@Setter
public class FavoriteToggleRequestDTO {
    /**
     * 用途：目标ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull；注解：非 null。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:89-116, cmn:common/FavoriteTargetTyp...
     * 非法处理：缺 → 400（E1）（拒绝）。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:89-116, cmn:common/FavoriteTargetTyp...。
     */
    @Schema(description = "目标ID")
    @NotNull(message = "目标ID不能为空")
    private Long target_id_wsh;

    /**
     * 用途：merchant/keeper/service。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：FavoriteTargetType.requireSupported 白名单；注解：非空（trim 后非空白）。
     * 约束：白名单：见合法值。校验来源：pb:operation/service/impl/FavoriteServiceImpl.java:89-116, cmn:common/FavoriteTargetTyp...
     * 非法处理：空 → 400；未知 → BusinessException 400（:57-63）（拒绝）。
     * 来源：pb:operation/service/impl/FavoriteServiceImpl.java:89-116, cmn:common/FavoriteTargetTyp...。
     */
    @Schema(description = "目标类型")
    @NotBlank(message = "目标类型不能为空")
    private String target_type_wsh;
}
