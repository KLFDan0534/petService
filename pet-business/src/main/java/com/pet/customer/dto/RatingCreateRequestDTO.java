package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 提交服务评价请求，须关联本人已完成订单与对应目标。
 *
 * <p>请求体说明：未知 JSON 字段默认 IGNORED（Spring Boot Jackson 默认忽略未知属性，不进 DTO、不落库）；
 * 字段校验注解仅在调用方使用 {@code @Valid} 时生效，未加时静默失效。
 */
@Getter
@Setter
public class RatingCreateRequestDTO {
    /** 合法值：须存在且为本人已完成订单。；非法处理：非法 → 400/404（:125-152）（拒绝）。 */
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /** 合法值：须与订单对应目标一致。；非法处理：不一致 → 400（:190-196）（拒绝）。 */
    @Schema(description = "评价目标ID")
    private Long target_id_wsh;

    /** 合法值：merchant/keeper/service。；非法处理：未知 → BusinessException（:193）（拒绝）；注意 BusinessException(String) 默认 code=500，属错误码误报。 */
    @Schema(description = "评价目标类型")
    private String target_type_wsh;

    /** 合法值：1..5。；非法处理：越界 → BusinessException（:117-118，code=500，见 E3）（拒绝）。 */
    @Schema(description = "评分")
    private Integer score_wsh;

    /** 合法值：无限制。；非法处理：无注解且 Service 未见校验，原样使用/落库（STORED）。 */
    @Schema(description = "评价内容")
    private String content_wsh;

    /** 合法值：无校验，原样落库。；非法处理：原样入库。 */
    @Schema(description = "图片列表")
    private String images_wsh;
}
