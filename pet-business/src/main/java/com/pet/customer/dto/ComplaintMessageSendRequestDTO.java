package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 发送投诉沟通消息请求，文字与附件不可同时为空。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Data
public class ComplaintMessageSendRequestDTO {
    /**
     * 用途：消息内容。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：与 file_url 不能同时为空；≤1000 字。
     * 约束：归属/范围：见合法值。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:517-536
     * 非法处理：空组合/超长 → 400（:523-527）（拒绝）。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:517-536。
     */
    @Schema(description = "消息内容")
    private String content_wsh;

    /**
     * 用途：图片附件URL。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：trim。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ComplaintServiceImpl.java:517-536
     * 非法处理：与 content 同判空。
     * 来源：pb:customer/service/impl/ComplaintServiceImpl.java:517-536。
     */
    @Schema(description = "图片附件URL")
    private String file_url_wsh;
}
