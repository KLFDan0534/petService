package com.pet.system.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户视图对象（面向用户端资料页 Profile/ProfileAccountEdit/AccountSecurity 与管理端用户列表/详情）。
 *
 * <p>展示用途：展示用户资料、实名信息、账号状态与角色。本类存在两套来源与口径（重要）：
 * <ul>
 *   <li>用户端：{@code UserServiceImpl#toUserVO}（pet-system/.../service/impl/UserServiceImpl.java:672-692），
 *       phone/email 经 {@code maskPhone/maskEmail} 脱敏（:678-679），roles 单独查；</li>
 *   <li>管理端：{@code User#toVO}（User.java:107-111）以 {@code BeanUtil.copyProperties} 全量拷贝，phone/email/id_card 均为明文。</li>
 * </ul>
 * 客户端传值一般不生效；例外：管理端 {@code PUT /api/users/{id}/status} 复用本 VO 作入参
 * （UserController.java:335-336），仅取 status_wsh。
 *
 * <p>敏感提示（未改代码）：{@code id_card_no_wsh} 明文下发且前端回填输入框（P0）；
 * 管理端 phone_wsh / email_wsh 明文、与用户端脱敏形成双口径（P1）。详见各字段注释。
 */
@Getter
@Setter
public class UserVO {
    /**
     * 展示含义：用户 ID。
     * 数据来源：用户端 {@code user.getId_wsh()}（UserServiceImpl.java:674）/ 管理端 BeanUtil（User.java:109）。
     * 计算/格式化：否。null 可能性：非 null（DB 主键）。
     */
    @Schema(description = "用户ID")
    private Long id_wsh;
    /**
     * 展示含义：用户名。
     * 数据来源：用户端 :675 / 管理端 BeanUtil。计算/格式化：否。null 可能性：非 null（唯一）。
     */
    @Schema(description = "用户名")
    private String username_wsh;
    /**
     * 展示含义：用户昵称，界面优先展示。
     * 数据来源：用户端 :676 / 管理端 BeanUtil。计算/格式化：否。
     * null 可能性：可 null；前端 {@code nickname || username} 兜底（UserLayout.vue:290）。
     */
    @Schema(description = "昵称")
    private String nickname_wsh;
    /**
     * 展示含义：手机号。
     * 数据来源：用户端 {@code maskPhone(user.getPhone_wsh())}（:678,699-708）；管理端 {@code User.toVO}
     * 经 BeanUtil 全量拷贝为明文（User.java:36-38,109）。
     * 计算/格式化：用户端脱敏（形如 138****1234）；管理端无脱敏。
     * null 可能性：可 null。
     * 敏感提示：P1——同一 VO 双口径，管理端 GET /users 列表明文（BeanUtil 拷贝，见 UserServiceImpl.java:374,396），
     * 前端 AdminCoupons.vue:206 等直接显示；如实标注，未改代码。
     */
    @Schema(description = "手机号")
    private String phone_wsh;
    /**
     * 展示含义：头像 URL。数据来源：用户端 :680 / 管理端 BeanUtil。计算/格式化：否。
     * null 可能性：可 null；前端 {@code || ''} 兜底（UserLayout.vue:289）。
     */
    @Schema(description = "头像URL")
    private String avatar_wsh;
    /**
     * 展示含义：用户性别。数据来源：用户端 :681 / 管理端 BeanUtil。计算/格式化：否。null 可能性：可 null。
     * 状态映射：0 未知 / 1 男 / 2 女（本类及 User.java:45 口径），statusMaps.js 无性别映射表。
     */
    @Schema(description = "性别：0-未知 1-男 2-女")
    private Integer gender_wsh;
    /**
     * 展示含义：用户邮箱。
     * 数据来源：用户端 {@code maskEmail(user.getEmail_wsh())}（:679,714-726）；管理端 BeanUtil 全量拷贝为明文（User.java:48-50,109）。
     * 计算/格式化：用户端脱敏（形如 ab***@example.com）；管理端无脱敏。
     * null 可能性：可 null；前端 ProfileAccountEdit.vue:251 再次 maskEmail（幂等）。
     * 敏感提示：P1——管理端明文（同 phone_wsh 双口径），如实标注，未改代码。
     */
    @Schema(description = "邮箱")
    private String email_wsh;
    /**
     * 展示含义：用户真实姓名（实名信息）。
     * 数据来源：用户端 :682 / 管理端 BeanUtil。计算/格式化：否（无脱敏）。
     * null 可能性：可 null；前端 ProfileAccountEdit.vue:266 回填。
     */
    @Schema(description = "真实姓名")
    private String real_name_wsh;
    /**
     * 展示含义：身份证号。
     * 数据来源：用户端 {@code setId_card_no_wsh(user.getId_card_no_wsh())} 明文（UserServiceImpl.java:683）；
     * 管理端 BeanUtil 全量拷贝亦明文（User.java:56-58,109）。
     * 计算/格式化：否——本 VO 无脱敏 getter（对比 RealNameReviewVO.java:37-43 的前 6 后 4 脱敏）。
     * null 可能性：可 null。
     * 敏感提示：P0——身份证明文下发，且前端 ProfileAccountEdit.vue:267 直接回填到 :131 输入框明文展示；
     * 同一 toUserVO 中 phone/email 已脱敏而身份证未脱敏，属遗漏。如实标注，未改代码。
     */
    @Schema(description = "身份证号")
    private String id_card_no_wsh;
    /**
     * 展示含义：实名认证状态。
     * 数据来源：用户端 :684 / 管理端 BeanUtil。计算/格式化：否，数字码原值。null 可能性：非 null（DB 默认 0）。
     * 状态映射：0 未实名 / 1 待审核 / 2 已认证 / 3 已驳回；与 statusMaps.js:95-100 {@code RealNameStatus}
     * 语义一致（文案略异）；前端 profileRequirements.js:36 以 {@code ===2} 判定已实名。
     */
    @Schema(description = "实名状态：0-未认证 1-待审核 2-已认证 3-已驳回")
    private Integer real_name_status_wsh;
    /**
     * 展示含义：用户地址。数据来源：用户端 :685 / 管理端 BeanUtil。计算/格式化：否。null 可能性：可 null。
     */
    @Schema(description = "地址")
    private String address_wsh;
    /**
     * 展示含义：用户纬度。数据来源：用户端 :686 / 管理端 BeanUtil。计算/格式化：否。
     * null 可能性：可 null（AgentServiceImpl.java:1289 判空后回退）。
     */
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;
    /**
     * 展示含义：用户经度。数据来源：用户端 :687 / 管理端 BeanUtil。计算/格式化：否。
     * null 可能性：可 null（同上）。
     */
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;
    /**
     * 展示含义：账号启用状态。
     * 数据来源：用户端 :688 / 管理端 BeanUtil；另管理端 {@code PUT /api/users/{id}/status} 以本 VO 为入参只取此字段。
     * 计算/格式化：否。null 可能性：非 null。
     * 状态映射：0 禁用 / 1 启用；与 statusMaps.js:102-105 {@code UserStatus}（0 封禁 / 1 正常）语义一致。
     * 风险提示：管理端 status 写入无值域白名单（UpdateUserStatusRequestDTO 仅 @NotNull），非法整数可用（04-status §4），未改代码。
     */
    @Schema(description = "状态：0-禁用 1-启用")
    private Integer status_wsh;
    /**
     * 展示含义：是否已设置支付密码（布尔标记，不返回密文）。
     * 数据来源：{@code StringUtils.hasText(user.getPayment_password_wsh())}（UserServiceImpl.java:691）。
     * 计算/格式化：是，由密文是否存在派生布尔值。null 可能性：非 null；前端 AccountSecurity.vue:209 显示「已设置/未设置」。
     */
    @Schema(description = "是否已设置支付密码")
    private Boolean payment_password_set_wsh;
    /**
     * 展示含义：用户角色编码列表，供前端权限判断。
     * 数据来源：用户端 {@code roleMapper.selectRoleCodesByUserId}（:690）；管理端 {@code User.toVO(roles)}（User.java:110）。
     * 计算/格式化：否。null 可能性：非 null 但可为空列表。状态映射：角色 code 集合，statusMaps.js 无角色映射。
     */
    @Schema(description = "角色列表")
    private List<String> roles_wsh;
    /**
     * 展示含义：用户创建时间。数据来源：用户端 :689 / 管理端 BeanUtil（DB created_at_wsh，FieldFill.INSERT，User.java:95）。
     * 计算/格式化：否。null 可能性：非 null（插入填充）。
     */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
