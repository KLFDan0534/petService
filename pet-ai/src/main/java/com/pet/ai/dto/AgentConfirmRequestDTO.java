package com.pet.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 智能下单 confirm 阶段请求：凭会话ID落单，可选自动支付。
 * <p>
 * 一个会话只能下一单：服务端用 status 的 CAS 占用会话，重复点击会被挡住。
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO；服务端私有 ObjectMapper（AgentSessionStoreImpl 读写
 * state_json、ChromaService 解析向量结果）与 HTTP 请求绑定隔离，不适用于本请求体。
 */
@Data
public class AgentConfirmRequestDTO {

    /**
     * 用途：会话ID，confirm 凭此 CAS 占用会话并落单。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank}（调用方带 {@code @Valid}，注解生效），
     * 另由 Service 校验归属本人且状态为 AWAIT_CONFIRM。
     * 合法值：本人名下、状态 AWAIT_CONFIRM 且有方案的会话；约束：状态 CAS 占用，重复确认被挡。
     * 非法处理：空 → 400；不存在/已下单/无方案 → 400。
     */
    @NotBlank(message = "会话ID不能为空")
    @Schema(description = "会话ID（message 接口返回）")
    private String session_id_wsh;

    /**
     * 用途：是否自动支付。
     * 来源：客户端 JSON；必填性：SOFT，可空；合法值：{@code true}/{@code false}/{@code null}。
     * 约束：{@code null} 按 false 处理；非法处理：{@code null} → 只创建待支付订单，不自动扣款。
     */
    @Schema(description = "是否自动支付")
    private Boolean auto_pay_wsh;

    /**
     * 用途：{@code auto_pay=true} 时必需的支付密码。
     * 来源：客户端 JSON；必填性：LOGICAL（Service 条件校验，非注解强制）。
     * 合法值：通过 BCrypt 比对的本人支付密码；约束：仅 {@code auto_pay=true} 时校验。
     * 非法处理：缺失/错误 → 返回 {@code needs_user_input}（{@code ask_payment_password}），不建单。
     */
    @Schema(description = "支付密码（auto_pay 为 true 时必填）")
    private String payment_password_wsh;
}
