package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * 提交投诉请求，须关联本人订单与消费过的商家。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class ComplaintCreateRequestDTO {
    /** 合法值：@NotBlank + ≤100 字；注解：非空（trim 后非空白）。；非法处理：空 → 400；超长 → Service 400（:382）（拒绝）。 */
    @Schema(description = "投诉标题")
    @NotBlank(message = "投诉标题不能为空")
    private String title_wsh;

    /** 合法值：@NotBlank + ≤2000 字；注解：非空（trim 后非空白）。；非法处理：空 → 400；超长 → 400（:385）（拒绝）。 */
    @Schema(description = "投诉内容")
    @NotBlank(message = "投诉内容不能为空")
    private String content_wsh;

    /** 合法值：须是本人订单。；非法处理：非本人 → 403（:629）。 */
    @Schema(description = "关联订单ID")
    private Long order_id_wsh;

    /** 合法值：须存在且本人消费过。；非法处理：非法 → 404/403（:650,402-407）。 */
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "投诉目标ID")
    private Long target_id_wsh;

    /** 合法值：无白名单校验，原样落库。；非法处理：任意字符串被接受；非法值只影响后续 keeper 分支判定（STORED）。 */
    @Schema(description = "投诉目标类型")
    private String target_type_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "图片列表")
    private String images_wsh;
}
