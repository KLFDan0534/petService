package com.pet.boarding.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 看护者请假申请提交请求。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class KeeperLeaveCreateRequestDTO {
    /**
     * 用途：看护者ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull + 属于本商家；注解：非 null。
     * 约束：归属/范围：见合法值。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:95-98,314-324（日期/看护者二次校验）
     * 非法处理：缺 → 400；非本商家 → 403（:301-302）（拒绝）。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:95-98,314-324（日期/看护者二次校验）。
     */
    @Schema(description = "看护者ID")
    @NotNull(message = "看护者不能为空")
    private Long keeper_id_wsh;

    /**
     * 用途：开始日期。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull 且 ≤ end_date；注解：非 null。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:95-98,314-324（日期/看护者二次校验）
     * 非法处理：缺/倒序 → 400（:320-324）（拒绝）。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:95-98,314-324（日期/看护者二次校验）。
     */
    @Schema(description = "开始日期")
    @NotNull(message = "开始日期不能为空")
    private LocalDate start_date_wsh;

    /**
     * 用途：结束日期。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull 且 ≥ start_date；注解：非 null。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:95-98,314-324（日期/看护者二次校验）
     * 非法处理：缺/倒序 → 400（:320-324）（拒绝）。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:95-98,314-324（日期/看护者二次校验）。
     */
    @Schema(description = "结束日期")
    @NotNull(message = "结束日期不能为空")
    private LocalDate end_date_wsh;

    /**
     * 用途：请假原因。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：trim 后存。
     * 约束：无额外白名单/范围约束。校验来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:95-98,314-324（日期/看护者二次校验）
     * 非法处理：空串 → null（:355）。
     * 来源：pb:boarding/service/impl/KeeperLeaveServiceImpl.java:95-98,314-324（日期/看护者二次校验）。
     */
    @Schema(description = "请假原因")
    private String reason_wsh;
}
