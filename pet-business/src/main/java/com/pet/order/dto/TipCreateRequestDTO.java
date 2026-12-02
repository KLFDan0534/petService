package com.pet.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 用户打赏（支付小费）的请求体；针对已完成且属于本人的订单。
 * <p>输入来源：客户端提交的 JSON 请求体；请求中未声明的未知 JSON 字段由 Jackson 默认静默丢弃（IGNORED），
 * 项目无 HTTP 全局 Jackson 定制器，不会因此拒绝请求。
 * <p>校验说明：字段上的校验注解存在，但实际是否生效取决于调用方是否 {@code @Valid}；
 * 本 DTO 对应端点已加 {@code @Valid}，注解在 Controller 生效。
 */
@Getter
@Setter
public class TipCreateRequestDTO {
    /**
     * 用途：订单ID
     * 输入来源：客户端 JSON（@Valid @RequestBody，TipController.java:80）
     * 必填性：HARD：@NotNull 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：已完成且属本人订单
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→400；非本人→403
     */
    @Schema(description = "订单ID")
    @NotNull(message = "订单ID不能为空")
    private Long order_id_wsh;
    /**
     * 用途：接收用户ID
     * 输入来源：客户端 JSON（@Valid @RequestBody，TipController.java:80）
     * 必填性：无校验（FREE）
     * 合法值：用户ID；空则默认本单看护者
     * 约束：无长度/范围/白名单约束
     * 非法处理：非法ID→记账时报错
     */
    @Schema(description = "接收用户ID")
    private Long to_user_id_wsh;
    /**
     * 用途：小费金额
     * 输入来源：客户端 JSON（@Valid @RequestBody，TipController.java:80）
     * 必填性：HARD：@NotNull 注解强制，本端点已加 @Valid，由 Controller 强制校验
     * 合法值：@NotNull；实际须>0（记账层）
     * 约束：注解强制 + Service 后续校验
     * 非法处理：缺→400；≤0→400；记账层校验金额 > 0；实体 @DecimalMin(0.01)/@DecimalMax(10000) 对 DTO 不生效
     */
    @Schema(description = "小费金额")
    @NotNull(message = "小费金额不能为空")
    private BigDecimal amount_wsh;
    /**
     * 用途：小费留言
     * 输入来源：客户端 JSON（@Valid @RequestBody，TipController.java:80）
     * 必填性：无校验（FREE）
     * 合法值：任意留言
     * 约束：无长度/范围/白名单约束
     * 非法处理：原样落库；实体 @Size(max=500) 对 DTO 不生效；DB 列 varchar(200) 更严，超长在 DB 层被截断/报错
     */
    @Schema(description = "小费留言")
    private String message_wsh;
}
