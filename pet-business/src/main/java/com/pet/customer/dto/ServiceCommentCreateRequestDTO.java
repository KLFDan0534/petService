package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 【服务评价请求】宠物主对已完成订单的服务打分。
 * 评价对象固定为服务（target_type_wsh = service），商家评分由旗下服务评价汇总得出。
 */
@Data
public class ServiceCommentCreateRequestDTO {
    @Schema(description = "订单ID（须为当前用户已完成订单）")
    private Long order_id_wsh;
    @Schema(description = "评分 1-5")
    private Integer score_wsh;
    @Schema(description = "评价内容（选填）")
    private String content_wsh;
}
