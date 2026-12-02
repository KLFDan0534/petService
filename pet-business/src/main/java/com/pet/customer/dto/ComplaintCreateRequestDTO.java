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
    /**
     * 用途：投诉标题。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotBlank + ≤100 字；注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680
     * 非法处理：空 → 400；超长 → Service 400（:382）（拒绝）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680。
     */
    @Schema(description = "投诉标题")
    @NotBlank(message = "投诉标题不能为空")
    private String title_wsh;

    /**
     * 用途：投诉内容。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotBlank + ≤2000 字；注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680
     * 非法处理：空 → 400；超长 → 400（:385）（拒绝）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680。
     */
    @Schema(description = "投诉内容")
    @NotBlank(message = "投诉内容不能为空")
    private String content_wsh;

    /**
     * 用途：关联订单ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：须是本人订单。
     * 约束：归属/范围：见合法值。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680
     * 非法处理：非本人 → 403（:629）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680。
     */
    @Schema(description = "关联订单ID")
    private Long order_id_wsh;

    /**
     * 用途：所属商家ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：须存在且本人消费过。
     * 约束：归属/范围：见合法值。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680
     * 非法处理：非法 → 404/403（:650,402-407）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680。
     */
    @Schema(description = "所属商家ID")
    private Long merchant_id_wsh;

    /**
     * 用途：显式优先，否则取订单 keeper_id 或 merchant_id。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680。
     */
    @Schema(description = "投诉目标ID")
    private Long target_id_wsh;

    /**
     * 用途：keeper / merchant（显式优先，否则由订单推导）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无白名单校验，原样落库。
     * 约束：白名单：见合法值。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680
     * 非法处理：任意字符串被接受；非法值只影响后续 keeper 分支判定（STORED）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680。
     */
    @Schema(description = "投诉目标类型")
    private String target_type_wsh;

    /**
     * 用途：图片列表（逗号分隔）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:354-362,618-680。
     */
    @Schema(description = "图片列表")
    private String images_wsh;
}
