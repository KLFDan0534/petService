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
    /** 合法值：@NotNull + 非本人；注解：非 null。；非法处理：缺 → 400；等于自己 → 400（:147-154）（拒绝）。 */
    @Schema(description = "接收者用户ID")
    @NotNull(message = "receiver cannot be empty")
    private Long to_user_id_wsh;

    /** 合法值：与附件不能同时为空；≤MAX_CONTENT_LENGTH。；非法处理：空组合/超长 → 400（:159-164）（拒绝）。 */
    @Schema(description = "消息内容")
    private String content_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /** 合法值：ALLOWED_TYPES 白名单，小写归一。；非法处理：未知 → 400（:311-317）；空值服务端补 text/image（拒绝）。 */
    @Schema(description = "消息类型")
    private String type_wsh;

    /** 合法值：trim 后非空才作为附件。；非法处理：空 → null。 */
    @Schema(description = "文件URL")
    private String file_url_wsh;
}
