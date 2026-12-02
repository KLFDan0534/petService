package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 发送聊天消息请求，文字与附件不可同时为空，类型经白名单归一。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class ChatSendRequestDTO {
    /**
     * 用途：接收者用户ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填：HARD 校验注解强制（取决于调用方是否加 @Valid；未加时注解静默失效）。
     * 合法值：@NotNull + 非本人；注解：非 null。
     * 约束：归属/范围：见合法值。校验来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325
     * 非法处理：缺 → 400；等于自己 → 400（:147-154）（拒绝）。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325。
     */
    @Schema(description = "接收者用户ID")
    @NotNull(message = "receiver cannot be empty")
    private Long to_user_id_wsh;

    /**
     * 用途：文字内容（trim）。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：与附件不能同时为空；≤MAX_CONTENT_LENGTH。
     * 约束：归属/范围：见合法值。校验来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325
     * 非法处理：空组合/超长 → 400（:159-164）（拒绝）。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325。
     */
    @Schema(description = "消息内容")
    private String content_wsh;

    /**
     * 用途：订单ID。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：无校验（无注解且 Service 未见校验）。
     * 合法值：无限制。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325
     * 非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325。
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 用途：text/image/video/file；空时按附件推断。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：由 Service 显式校验或白名单约束。
     * 合法值：ALLOWED_TYPES 白名单，小写归一。
     * 约束：白名单：见合法值。校验来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325
     * 非法处理：未知 → 400（:311-317）；空值服务端补 text/image（拒绝）。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325。
     */
    @Schema(description = "消息类型")
    private String type_wsh;

    /**
     * 用途：附件 URL。
     * 输入来源：客户端 JSON（@RequestBody DTO）。
     * 必填性：可选（有默认值/trim 等兜底）。
     * 合法值：trim 后非空才作为附件。
     * 约束：无额外白名单/范围约束。校验来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325
     * 非法处理：空 → null。
     * 来源：pb:customer/service/impl/ChatServiceImpl.java:144-169,305-325。
     */
    @Schema(description = "文件URL")
    private String file_url_wsh;
}
