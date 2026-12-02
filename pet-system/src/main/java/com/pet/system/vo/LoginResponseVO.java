package com.pet.system.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.util.List;

/**
 * 登录成功响应（面向登录页 Login.vue / 用户布局 UserLayout.vue，登录接口返回）。
 *
 * <p>展示用途：携带 JWT 令牌与当前用户基本信息/角色，供前端保存会话、渲染用户身份与菜单权限。
 * 由服务端组装（{@code UserServiceImpl#buildLoginResponse}，
 * pet-system/.../service/impl/UserServiceImpl.java:652-666），为只读响应对象，客户端传值不生效。
 *
 * <p>敏感提示：{@code access_token_wsh / refresh_token_wsh} 令牌明文下发属认证设计需要
 * （前端 auth.js:47-48 存 localStorage、request.js 注入 Bearer），禁止写入日志/埋点（P3，未改代码）。
 */
@Getter
@Setter
public class LoginResponseVO {
    /**
     * 展示含义：访问令牌（JWT），前端存 localStorage 并在请求头以 Bearer 注入。
     * 数据来源：{@code jwtUtil.generateAccessToken(...)}（UserServiceImpl.java:654,658）。
     * 计算/格式化：是，JWT 生成。null 可能性：非 null（生成失败抛异常）。
     * 敏感提示：明文下发属认证设计需要；禁止打印日志（P3）。
     */
    @Schema(description = "访问令牌")
    private String access_token_wsh;

    /**
     * 展示含义：刷新令牌（JWT，仅含 userId），用于访问令牌过期后续期。
     * 数据来源：{@code jwtUtil.generateRefreshToken(...)}（:655,659）。
     * 计算/格式化：是，JWT 生成。null 可能性：非 null；前端 request.js:88-90 存 localStorage。
     * 敏感提示：明文下发属认证设计需要；禁止打印日志（P3）。
     */
    @Schema(description = "刷新令牌")
    private String refresh_token_wsh;

    /** 展示含义：当前登录用户 ID。数据来源：{@code user.getId_wsh()}（:660）。计算/格式化：否。null：非 null（AUTO 自增）。 */
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /** 展示含义：登录用户名。数据来源：{@code user.getUsername_wsh()}（:661）。计算/格式化：否。null：非 null（登录按此查得，:159）。 */
    @Schema(description = "用户名")
    private String username_wsh;

    /**
     * 展示含义：用户昵称，界面优先展示。
     * 数据来源：{@code user.getNickname_wsh()}（:662）。计算/格式化：否。
     * null 可能性：可为 null；前端布局用 {@code nickname || username} 兜底（UserLayout.vue:290）。
     */
    @Schema(description = "昵称")
    private String nickname_wsh;

    /**
     * 展示含义：头像 URL。
     * 数据来源：{@code user.getAvatar_wsh()}（:663）。计算/格式化：否。
     * null 可能性：可为 null；前端以 {@code avatar_wsh || ''} 兜底（UserLayout.vue:289）。
     */
    @Schema(description = "头像URL")
    private String avatar_wsh;

    /**
     * 展示含义：角色编码列表，供前端生成菜单与权限判断。
     * 数据来源：{@code roleMapper.selectRoleCodesByUserId}（:653,664）。
     * 计算/格式化：否。null 可能性：非 null 但可为空列表；前端 Login.vue:179 / AdminLayout.vue:12 以 {@code || []} 兜底。
     * 状态映射：角色 code 集合（如 OWNER/KEEPER/ADMIN），statusMaps.js 无角色映射表。
     */
    @Schema(description = "角色列表")
    private List<String> roles_wsh;
}
