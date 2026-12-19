package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 提交工单请求，须关联本人订单与存在的商家。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class TicketCreateRequestDTO {
    /** 合法值：须存在。；非法处理：非法 → 404（:641-642）。 */
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;

    /** 合法值：须为本人订单。；非法处理：非本人 → 403（:608）。 */
    @Schema(description = "关联订单ID")
    private Long order_id_wsh;

    /** 合法值：@NotBlank；注解：非空（trim 后非空白）。；非法处理：空 → 400（E1）（拒绝）。 */
    @Schema(description = "工单标题")
    @NotBlank(message = "工单标题不能为空")
        private String title_wsh;

    /** 合法值：@NotBlank；注解：非空（trim 后非空白）。；非法处理：空 → 400（E1）（拒绝）。 */
    @Schema(description = "工单内容")
    @NotBlank(message = "工单内容不能为空")
        private String content_wsh;

    /** 合法值：无白名单。；非法处理：任意字符串原样落库（STORED）。 */
    @Schema(description = "工单分类")
        private String category_wsh;

    /** 合法值：null 默认 medium；无白名单。；非法处理：任意字符串原样落库（:251）（STORED）。 */
    @Schema(description = "工单优先级")
        private String priority_wsh;
}
