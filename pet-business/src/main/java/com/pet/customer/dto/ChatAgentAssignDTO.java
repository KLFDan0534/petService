package com.pet.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 【商家客服分配结果】用户从订单或商家页联系商家客服时返回的客服与商家信息。
 * <p>本类为服务端组装的响应对象，字段值由服务端生成/派生，客户端传值不生效。
 */
@Data
public class ChatAgentAssignDTO {
    @Schema(description = "客服用户ID")
    private Long user_id_wsh;
    @Schema(description = "客服名称")
    private String name_wsh;
    @Schema(description = "客服头像URL")
    private String avatar_wsh;
    @Schema(description = "所属商家名称")
    private String merchant_name_wsh;
}
