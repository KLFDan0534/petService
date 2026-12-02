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
    /** 用途：要购买的套餐ID，与 plan_code 二选一且优先使用。来源：客户端 JSON（可选）。必填：LOGICAL（二者至少其一）。合法值：存在且状态为启用的套餐（来源：requireUsablePlan）。约束：status 必须=1 且 duration_days>0。非法处理：不存在→404；停用→400。 */
    @Schema(description = "会员套餐ID")
    private Long plan_id_wsh;

    /** 用途：套餐编码兜底查询（id 为空时使用）。来源：客户端 JSON（可选）。必填：LOGICAL。合法值：trim+大写后匹配启用套餐编码。约束：按编码 LIMIT 1 查询。非法处理：不存在→404。 */
    @Schema(description = "会员套餐编码")
    private String plan_code_wsh;

    /** 用途：支付方式。来源：客户端 JSON（可选）。必填：非强制（SOFT+LOGICAL）。合法值：balance/wechat/alipay（来源：MembershipOrderServiceImpl.SUPPORTED_PAY_METHODS）；空默认 balance；mock 已停用。约束：wechat/alipay 可下单但真正支付时被拦。非法处理：mock/未知值→400。 */
    @Schema(description = "支付方式：balance/wechat/alipay；用户主动支付仅支持balance")
    private String pay_method_wsh;

    /** 用途：客户端幂等请求ID，相同 ID 重复下单复用旧订单。来源：客户端 JSON。必填：HARD（@NotBlank，@Valid 生效）+ LOGICAL。合法值：trim 后非空且≤120 字符（来源：normalizeRequestId）。约束：按用户维度复用订单；不同用户复用则 403。非法处理：缺→400；超长→400；并发冲突回查。 */
    @NotBlank(message = "幂等请求ID不能为空")
    @Schema(description = "前端生成的幂等请求ID")
    private String request_id_wsh;

    /** 用途：订单备注。来源：客户端 JSON（可选）。必填：无校验（FREE）。合法值：无约束。约束：trim 后空白转 null。非法处理：无校验，原样入库。 */
    @Schema(description = "备注")
    private String remark_wsh;
}
