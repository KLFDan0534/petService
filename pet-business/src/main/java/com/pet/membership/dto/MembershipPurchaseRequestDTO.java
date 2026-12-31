package com.pet.membership.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * 会员开通/续费请求：用户 POST /api/membership/purchase 直接余额支付开通会员。
 * 使用场景：会员中心选择套餐后确认支付；Controller 使用 @Valid @RequestBody，字段注解生效。
 * 注意：会员订单已下线，开通与续费不再先建订单再支付，由服务端在同一事务里扣款、开通、发券。
 */
@Getter
@Setter
@Schema(description = "会员开通/续费请求")
public class MembershipPurchaseRequestDTO {
    /** 用途：要开通的会员套餐ID。来源：客户端 JSON（会员中心选中的套餐）。必填：是，服务端校验套餐存在且启用。 */
    @Schema(description = "会员套餐ID")
    private Long plan_id_wsh;

    /** 用途：钱包支付密码。来源：客户端 JSON。必填：HARD @NotBlank + @Pattern(6位数字)，服务端 BCrypt 校验。 */
    @NotBlank(message = "支付密码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "支付密码必须是 6 位数字")
    @Schema(description = "支付密码")
    private String payment_password_wsh;

    /** 用途：前端生成的幂等请求ID，重复提交只扣一次款、只续期一次。来源：客户端 JSON。必填：HARD @NotBlank。 */
    @NotBlank(message = "幂等请求ID不能为空")
    @Schema(description = "前端生成的幂等请求ID")
    private String request_id_wsh;
}
