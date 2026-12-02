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
    /**
     * 用途：所属商家ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：须存在。
     * 约束：归属/范围：见合法值。校验来源：pb:customer/service/impl/TicketServiceImpl.java:237-252
     * 非法处理：非法 → 404（:641-642）。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:237-252。
     */
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;

    /**
     * 用途：关联订单ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：须为本人订单。
     * 约束：归属/范围：见合法值。校验来源：pb:customer/service/impl/TicketServiceImpl.java:237-252
     * 非法处理：非本人 → 403（:608）。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:237-252。
     */
    @Schema(description = "关联订单ID")
    private Long order_id_wsh;

    /**
     * 用途：工单标题。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotBlank；注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:237-252
     * 非法处理：空 → 400（E1）（拒绝）。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:237-252。
     */
    @Schema(description = "工单标题")
    @NotBlank(message = "工单标题不能为空")
        private String title_wsh;

    /**
     * 用途：工单内容。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotBlank；注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/TicketServiceImpl.java:237-252
     * 非法处理：空 → 400（E1）（拒绝）。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:237-252。
     */
    @Schema(description = "工单内容")
    @NotBlank(message = "工单内容不能为空")
        private String content_wsh;

    /**
     * 用途：complaint/question/suggestion/other（无白名单）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无白名单。
     * 约束：白名单：见合法值。校验来源：pb:customer/service/impl/TicketServiceImpl.java:237-252
     * 非法处理：任意字符串原样落库（STORED）。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:237-252。
     */
    @Schema(description = "工单分类")
        private String category_wsh;

    /**
     * 用途：low/medium/high/urgent（无白名单）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：null 默认 medium；无白名单。
     * 约束：白名单：见合法值。校验来源：pb:customer/service/impl/TicketServiceImpl.java:237-252
     * 非法处理：任意字符串原样落库（:251）（STORED）。
     * 来源：pb:customer/service/impl/TicketServiceImpl.java:237-252。
     */
    @Schema(description = "工单优先级")
        private String priority_wsh;
}
