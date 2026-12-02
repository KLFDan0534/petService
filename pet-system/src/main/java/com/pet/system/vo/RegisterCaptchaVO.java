package com.pet.system.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 注册验证码下发响应（面向注册页 Register.vue 的注册验证码请求接口）。
 *
 * <p>展示用途：返回注册手机号、验证码与有效期，用于注册流程。由服务端组装
 * （{@code UserServiceImpl#requestRegisterCaptcha}，
 * pet-system/.../service/impl/UserServiceImpl.java:135-147），为只读响应对象。
 *
 * <p>敏感提示（P0，未改代码）：{@code captcha_wsh} 为验证码明文。交叉验证 X-21 确认
 * 当前代码无任何环境分支，对所有环境一律明文下发（:144），前端 Register.vue:247-248 直接显示
 * 「模拟验证码：${r.data.captcha_wsh}」；{@code UserServiceImpl.java:132} 注释亦自认
 * 「开发调试阶段直接返回验证码明文，生产环境短信发送后不应返回」。生产环境应关闭明文下发。
 */
@Getter
@Setter
public class RegisterCaptchaVO {
    /**
     * 展示含义：本次验证码对应的手机号（归一化后）。
     * 数据来源：{@code normalizePhone(phone)}（UserServiceImpl.java:136,143）。
     * 计算/格式化：是，手机号归一化。null 可能性：非 null（为空抛 BusinessException，:130-131）。
     */
    @Schema(description = "手机号")
    private String phone_wsh;
    /**
     * 展示含义：注册验证码明文，前端直接展示给用户完成注册。
     * 数据来源：{@code generateRegisterCaptcha()}（:139）→ {@code vo.setCaptcha_wsh(captcha)}（:144）。
     * 计算/格式化：否，服务端生成的验证码原值。
     * null 可能性：非 null。
     * 敏感提示：P0——验证码明文无条件下发（无环境开关，X-21），前端 Register.vue:248 直接显示；生产环境应停止下发，如实标注未改代码。
     */
    @Schema(description = "验证码")
    private String captcha_wsh;
    /**
     * 展示含义：验证码有效期（秒），前端倒计时用。
     * 数据来源：{@code (int) REGISTER_CAPTCHA_TTL_SECONDS}（:145），常量 300（5 分钟，注释 :130）。
     * 计算/格式化：是，常量转秒。null 可能性：非 null。
     */
    @Schema(description = "过期时间（秒）")
    private Integer expires_in_seconds_wsh;
}
