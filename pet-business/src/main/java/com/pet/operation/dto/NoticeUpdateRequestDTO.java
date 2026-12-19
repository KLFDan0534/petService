package com.pet.operation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 部分更新公告/Banner 请求，仅非 null 字段覆盖。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 * <p>status_wsh 合法值依据 StatusCode：0=隐藏/草稿、1=显示/发布；DTO 无范围白名单，非 null 直接覆盖落库。
 */
@Getter
@Setter
public class NoticeUpdateRequestDTO {
    /** 合法值：非 null 覆盖，无 @Valid。；非法处理：空串可落库。 */
    @Schema(description = "公告标题")
    private String title_wsh;
    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "公告内容")
    private String content_wsh;
    /** 合法值：归一化，默认 notice。；非法处理：任意值接受（STORED）。 */
    @Schema(description = "公告类型")
    private String type_wsh;
    /** 合法值：归一化（不校验白名单）。；非法处理：非法值可落库（:236）。 */
    @Schema(description = "投递方式")
    private String delivery_type_wsh;
    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "图片URL")
    private String image_url_wsh;
    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "链接URL")
    private String link_url_wsh;
    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "排序值")
    private Integer sort_order_wsh;
    /** 合法值：非 null 直接覆盖，无校验。；非法处理：任意 Integer 落库（:240）（STORED）。 */
    @Schema(description = "状态（0-草稿 1-发布）")
    private Integer status_wsh;
}
