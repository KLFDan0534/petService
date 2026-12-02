package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * 创建公告/Banner 请求，含投递方式、图片链接与排序状态。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 * <p>status_wsh 合法值依据 StatusCode：NOTICE_ACTIVE(1)=显示/发布、NOTICE_DRAFT(0)=隐藏/草稿；DTO 无范围白名单，任意整数原样落库。
 */
@Getter
@Setter
public class NoticeCreateRequestDTO {
    /**
     * 用途：公告标题。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotBlank；注解：非空（trim 后非空白）。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395
     * 非法处理：空 → 400（E1）（拒绝）。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395。
     */
    @Schema(description = "公告标题")
    @NotBlank(message = "标题不能为空")
    private String title_wsh;

    /**
     * 用途：公告内容。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：notice 类型必填；其他类型空 → ""。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395
     * 非法处理：notice 空 → BusinessException（:186）（拒绝）；注意 BusinessException(String) 默认 code=500，属错误码误报。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395。
     */
    @Schema(description = "公告内容")
    private String content_wsh;

    /**
     * 用途：notice / banner 等（normalizeType 小写归一）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：trim+lowercase；无枚举白名单。
     * 约束：白名单：见合法值。校验来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395
     * 非法处理：任意值接受；非 notice 跳过投递校验（STORED）。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395。
     */
    @Schema(description = "公告类型")
    private String type_wsh;

    /**
     * 用途：popup,notification,broadcast 逗号组合。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：notice 时每项 ∈ popup/notification/broadcast。
     * 约束：有 Service 显式校验/白名单（见非法处理与来源）。校验来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395
     * 非法处理：非法 → BusinessException（:331-339）（拒绝）；注意 BusinessException(String) 默认 code=500，属错误码误报。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395。
     */
    @Schema(description = "投递方式")
    private String delivery_type_wsh;

    /**
     * 用途：图片URL。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无校验。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395
     * 非法处理：原样落库（STORED）。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395。
     */
    @Schema(description = "图片URL")
    private String image_url_wsh;

    /**
     * 用途：链接URL。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无校验。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395
     * 非法处理：原样落库（STORED）。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395。
     */
    @Schema(description = "链接URL")
    private String link_url_wsh;

    /**
     * 用途：排序值。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：null 默认 0。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395
     * 非法处理：任意 Integer 落库（STORED）。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395。
     */
    @Schema(description = "排序值")
    private Integer sort_order_wsh;

    /**
     * 用途：状态（0-草稿 1-发布）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：null 默认 NOTICE_ACTIVE；无范围校验。
     * 约束：无额外白名单/范围约束。校验来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395
     * 非法处理：任意 Integer 原样落库（:199）（STORED）。
     * 来源：pb:operation/service/impl/NoticeServiceImpl.java:180-199,331-395。
     */
    @Schema(description = "状态（0-草稿 1-发布）")
    private Integer status_wsh;
}
