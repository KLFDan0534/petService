package com.pet.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 注册请求体（{@code POST /api/auth/register}）。
 * <p>
 * 输入来源：客户端 JSON（{@code @RequestBody} DTO），端点带 {@code @Valid}，注解约束生效。
 * 未知字段：HTTP Jackson 默认忽略（IGNORED），不进本 DTO；dto 新增与 User 同名字段时 Register 路径的
 * {@code BeanUtil.copyProperties} 会全量拷贝（潜在回归风险，当前 DTO 不含 id/status/created_at，不可覆盖）。
 * 映射与风险：{@code username_wsh} 经全量拷贝原样落库，未做 HTML 转义（与 nickname 处理不一致，P2 待确认）；
 * 同一链路的注册验证码被无条件明文下发且无环境开关（见 captcha_wsh 字段注释）。
 */
@Getter
@Setter
public class RegisterRequestDTO {
    /**
     * 用途：注册用户名（唯一）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Size(min=3,max=50)} + 唯一性校验（调用方带 {@code @Valid}，注解生效）；
     * 合法值：3~50 个字符且未被占用；约束：长度/非空注解 + Service 唯一性校验。
     * 非法处理：空/越界 → 400，重复 → 400；风险：全量拷贝原样落库、未做 HTML 转义（与 nickname 的 HtmlUtils.htmlEscape 不一致），
     * 若前端以 v-html 渲染则存在存储型 XSS（P2 待确认，未改代码）。
     */
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度必须在3-50之间")
    @Schema(description = "用户名")
    private String username_wsh;

    /**
     * 用途：登录密码（BCrypt 加密存储）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Size(min=6,max=100)}（调用方带 {@code @Valid}，注解生效）；
     * 合法值：6~100 个字符；约束：长度/非空注解 + Service 覆盖加密；非法处理：空/越界 → 400（E1）。
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 100, message = "密码长度必须在6-100之间")
    @Schema(description = "密码")
    private String password_wsh;

    /**
     * 用途：注册手机号（唯一，服务端覆盖规范化值）。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Pattern(^1[3-9]\d{9}$)} + 唯一性校验（调用方带 {@code @Valid}，注解生效）；
     * 合法值：中国大陆 11 位手机号且未被绑定；约束：格式/非空注解 + Service 唯一性校验；非法处理：空/格式错 → 400，已绑定 → 400。
     */
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    @Schema(description = "手机号")
    private String phone_wsh;

    /**
     * 用途：6 位短信验证码，与 Redis 中该手机号的值比对。
     * 来源：客户端 JSON；必填性：HARD {@code @NotBlank} + {@code @Pattern(^\d{6}$)} + Redis 匹配（调用方带 {@code @Valid}，注解生效）；
     * 合法值：6 位数字且与 Redis 一致、未过期；约束：格式/非空注解 + Redis 校验；
     * 非法处理：空/格式错/错误/过期 → 400。
     * 风险：同一链路的验证码下发接口无条件明文返回验证码且无环境开关（代码层无防护），前端直接显示「模拟验证码」；相关字段如实标注，未改代码。
     */
    @NotBlank(message = "验证码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "验证码格式不正确")
    @Schema(description = "验证码")
    private String captcha_wsh;

    /**
     * 用途：昵称，可空。
     * 来源：客户端 JSON；必填性：SOFT（无注解）；合法值：无值域约束；约束：空时由服务端用 username 兜底，
     * 非空时做 {@code HtmlUtils.htmlEscape}（与 username_wsh 的处理不一致）；非法处理：空 → 使用 username 作昵称。
     */
    @Schema(description = "昵称")
    private String nickname_wsh;

    /**
     * 用途：注册邮箱，可空。
     * 来源：客户端 JSON；必填性：FREE（无注解无校验）；合法值：无校验（待确认）；约束：无；非法处理：原样落库（STORED）。
     */
    @Schema(description = "邮箱")
    private String email_wsh;

    /**
     * 用途：Cloudflare Turnstile 人机校验 token。
     * 来源：客户端 JSON；必填性：LOGICAL（Service 显式校验，非注解强制）；合法值：能通过 Turnstile 校验的 token；
     * 约束：Service 显式调用；非法处理：校验失败 → 400/403。
     */
    @Schema(description = "Cloudflare Turnstile 人机校验 token")
    private String turnstileToken;
}
