package com.pet.membership.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * 会员订单创建请求：用户 POST /api/membership-orders 购买会员套餐。
 * 使用场景：用户端或管理端代购下单；Controller 使用 @Valid @RequestBody（MembershipOrderController.java:66），字段注解生效。
 * 注意：未知 JSON 字段按框架默认 IGNORED；请求 DTO 不含 id/created_at/status 等服务端自动字段，订单状态固定由服务端置 pending；BusinessException(String) 默认 code=500（本类校验显式使用 400）。
 */
@Getter
@Setter
@Schema(description = "会员订单创建请求")
public class MembershipOrderCreateRequestDTO {
    @Schema(description = "会员套餐ID")
    private Long plan_id_wsh;

    @Schema(description = "会员套餐编码")
    private String plan_code_wsh;

    @Schema(description = "支付方式：balance/wechat/alipay；用户主动支付仅支持balance")
    private String pay_method_wsh;

    @NotBlank(message = "幂等请求ID不能为空")
    @Schema(description = "前端生成的幂等请求ID")
    private String request_id_wsh;

    @Schema(description = "备注")
    private String remark_wsh;
}
