package com.pet.system.entity;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.pet.system.vo.UserVO;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户账号实体，映射 {@code user_wsh} 表，承载登录身份、联系方式、实名资料与账号状态。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 用户 ID、账号状态、实名状态与时间字段由服务端维护；用户端 {@code PUT /api/users/me} 仅白名单复制少数字段。
 * 另需注意：管理端 {@code toVO} 使用同名字段全量拷贝，身份证号、手机号、邮箱存在明文下发风险
 * （来源：05-cross-evidence.md X-03）。
 */
@Getter
@Setter
@TableName("user_wsh")
@Schema(description = "用户实体")
public class User {

    /**
     * 用户ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 登录用户名，DB 建有唯一约束（来源：01-entity.md §四）。
     * 约束类型：HARD（DB varchar(50) NOT NULL，无默认值）。
     * 数据来源：注册时客户端提交；服务端当前未做 HTML 转义（05-cross-evidence.md X-20），
     * 若前端以 v-html 渲染需留意存储型 XSS。
     */
    @TableField(value = "username_wsh")
    @Schema(description = "用户名")
    private String username_wsh;

    /**
     * 登录密码（加密串），不参与 JSON 序列化（{@code @JsonIgnore}）。
     * 约束类型：HARD（DB varchar(255) NOT NULL，无默认值）。
     * 数据来源：注册/改密时由服务端加密后写入；客户端不应传入明文或改写。
     */
    @JsonIgnore
    @TableField(value = "password_wsh")
    @Schema(description = "密码")
    private String password_wsh;

    /**
     * 用户昵称。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：注册或用户资料编辑时提交，服务端做 HTML 转义后写入。
     */
    @TableField(value = "nickname_wsh")
    @Schema(description = "昵称")
    private String nickname_wsh;

    /**
     * 手机号，用于登录与找回密码。
     * 约束类型：SOFT（DB varchar(20)，可空，无 CHECK）。
     * 数据来源：注册时客户端提交（服务端覆盖校验后的值）；管理端视图中明文下发（05-cross-evidence.md X-03）。
     */
    @TableField(value = "phone_wsh")
    @Schema(description = "手机号")
    private String phone_wsh;

    /**
     * 头像 URL。
     * 约束类型：SOFT（DB varchar(500)，可空，无 CHECK）。
     * 数据来源：用户资料编辑时提交图片地址；客户端可修改。
     */
    @TableField(value = "avatar_wsh")
    @Schema(description = "头像URL")
    private String avatar_wsh;

    /**
     * 性别：0=未知、1=男、2=女，来源：DDL 列注释（本类 {@code @Schema} 亦列此值域）。
     * 约束类型：HARD（DB tinyint NOT NULL，默认 0，无 CHECK）。
     * 数据来源：用户资料编辑时提交；客户端可修改，但数据库不强制值域。
     */
    @TableField(value = "gender_wsh")
    @Schema(description = "性别：0-未知 1-男 2-女")
    private Integer gender_wsh;

    /**
     * 邮箱。
     * 约束类型：SOFT（DB varchar(100)，可空，无 CHECK）。
     * 数据来源：注册或资料编辑时提交；管理端视图中明文下发（05-cross-evidence.md X-03）。
     */
    @TableField(value = "email_wsh")
    @Schema(description = "邮箱")
    private String email_wsh;

    /**
     * 实名认证的真实姓名。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK）。
     * 数据来源：用户提交实名资料后由服务端写入；用户端资料白名单不含此字段。
     */
    @TableField(value = "real_name_wsh")
    @Schema(description = "真实姓名")
    private String real_name_wsh;

    /**
     * 身份证号码（敏感信息）。
     * 约束类型：SOFT（DB varchar(32)，可空，无 CHECK）。
     * 数据来源：实名认证提交；当前管理端视图与 {@code GET /api/users/me} 均明文下发
     * （来源：05-cross-evidence.md X-03），输出时应按合规要求脱敏。
     */
    @TableField(value = "id_card_no_wsh")
    @Schema(description = "身份证号")
    private String id_card_no_wsh;

    /**
     * 实名认证状态：0=未认证、1=待审核、2=已认证、3=已驳回，
     * 来源：UserProfileConstants 常量（04-status.md §5），DB 默认 0。
     * 约束类型：SOFT（DB tinyint NOT NULL，无 CHECK）——用户端资料白名单不含此字段，管理端走专用审核接口；
     * 非法值会被实名门槛判定为"未认证"（保守失败）。
     * 数据来源：用户提交/管理员审核流程写入；客户端不能直接指定。
     */
    @TableField(value = "real_name_status_wsh")
    @Schema(description = "实名状态：0-未认证 1-待审核 2-已认证 3-已驳回")
    private Integer real_name_status_wsh;

    /**
     * 实名审核驳回原因。
     * 约束类型：FREE（DB varchar(500)，无 CHECK，超长报 1406）。
     * 数据来源：管理员驳回时填写；用户不应直接改写。
     */
    @TableField(value = "reject_reason_wsh")
    @Schema(description = "实名审核驳回原因")
    private String reject_reason_wsh;

    /**
     * 支付密码，不参与 JSON 序列化（{@code @JsonIgnore}）。
     * 约束类型：SOFT（DB varchar(255)，可空，无 CHECK）。
     * 数据来源：用户设置时由服务端加密写入；客户端不应传入明文。
     */
    @JsonIgnore
    @TableField(value = "payment_password_wsh")
    @Schema(description = "支付密码")
    private String payment_password_wsh;

    /**
     * 联系地址。
     * 约束类型：FREE（DB varchar(255)，无 CHECK，超长报 1406）。
     * 数据来源：用户资料编辑时提交；客户端可修改。
     */
    @TableField(value = "address_wsh")
    @Schema(description = "地址")
    private String address_wsh;

    /**
     * 纬度。
     * 约束类型：SOFT（DB decimal(10,6)，可空，无 CHECK）。
     * 数据来源：用户授权定位或资料编辑时写入；客户端可提交，但服务端应校验范围。
     */
    @TableField(value = "latitude_wsh")
    @Schema(description = "纬度")
    private java.math.BigDecimal latitude_wsh;

    /**
     * 经度。
     * 约束类型：SOFT（DB decimal(10,6)，可空，无 CHECK）。
     * 数据来源：用户授权定位或资料编辑时写入；客户端可提交，但服务端应校验范围。
     */
    @TableField(value = "longitude_wsh")
    @Schema(description = "经度")
    private java.math.BigDecimal longitude_wsh;

    /**
     * 账号状态：0=禁用（StatusCode.USER_BANNED）、1=启用（StatusCode.USER_ACTIVE）。
     * 约束类型：SOFT（DB tinyint，默认 1，无 CHECK）——DTO 仅 {@code @NotNull}，
     * {@code PUT /api/users/{id}/status} 写入无值域白名单（P1，仅管理员可达，不构成提权），
     * 登录仅拦截 {@code ==0}，写 99 等值会绕过封禁语义（来源：04-status.md §4、05-cross-evidence.md X-04）。
     * 数据来源：注册默认置 1；管理员通过专用接口变更；普通客户端不可修改。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private Integer status_wsh;

    /**
     * 逻辑删除标志。约束类型：AUTO——由 MyBatis-Plus 逻辑删除自动注入，
     * 合法值 0=未删除、1=已删除。
     * 数据来源：删除时由框架写入；业务层不应手工写，客户端不可传入（{@code @JsonIgnore}）。
     */
    @JsonIgnore
    @TableLogic
    @TableField(value = "deleted_wsh")
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert/update 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;

    /**
     * 业务作用：将 User 实体对象转换为 UserVO 视图对象，并注入角色编码列表。
     * 注意事项：使用 hutool 的 BeanUtil 按同名字段拷贝；{@code @JsonIgnore} 只影响 JSON 序列化、不阻止 BeanUtil 拷贝，
     * 因此 id_card_no_wsh、phone_wsh、email_wsh 会明文带入管理端视图（05-cross-evidence.md X-03）。
     */
    public UserVO toVO(List<String> roles) {
        UserVO vo = new UserVO();
        BeanUtil.copyProperties(this, vo);
        vo.setRoles_wsh(roles);
        return vo;
    }
}
