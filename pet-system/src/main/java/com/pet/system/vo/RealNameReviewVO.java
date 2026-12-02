package com.pet.system.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

/**
 * 实名认证审核列表项视图对象（面向管理端实名审核页 AdminRealNameReviews.vue）。
 *
 * <p>展示用途：供管理员查看用户实名信息并审核（通过/驳回）。由服务端组装
 * （{@code RealNameReviewServiceImpl#toReviewVO}，
 * pet-system/.../service/impl/RealNameReviewServiceImpl.java:116-129）；控制器仅 ADMIN 可访问
 * （{@code RealNameReviewController.java:56-73}，{@code @PreAuthorize("hasRole('ADMIN')")}）。
 *
 * <p>敏感提示：{@code id_card_no_wsh} 经本类 getter 脱敏（前 6 后 4）后下发；
 * {@code phone_wsh / email_wsh} 为明文，但接口限管理员可见（P2，未改代码）。
 */
@Getter
@Setter
public class RealNameReviewVO {
    /**
     * 展示含义：审核记录 ID（实为用户 ID）。数据来源：{@code user.getId_wsh()}（:118）。计算/格式化：否。null：非 null。
     */
    @Schema(description = "审核记录ID")
    private Long id_wsh;
    /** 展示含义：用户名。数据来源：:119。计算/格式化：否。null：非 null。 */
    @Schema(description = "用户名")
    private String username_wsh;
    /** 展示含义：用户昵称。数据来源：:120。计算/格式化：否。null 可能性：可 null。 */
    @Schema(description = "昵称")
    private String nickname_wsh;
    /** 展示含义：用户提交的真实姓名。数据来源：:121。计算/格式化：否。null 可能性：可为 null（未提交实名）。 */
    @Schema(description = "真实姓名")
    private String real_name_wsh;
    /**
     * 展示含义：身份证号（前端展示脱敏值）。
     * 数据来源：set 明文（:122）；但本类 {@link #getId_card_no_wsh()} 覆盖 getter，序列化输出为脱敏串。
     * 计算/格式化：是，脱敏——长度≥10 时保留前 6 后 4、中间 8 位 {@code *}（如 110101********1234）。
     * null 可能性：可为 null（null 原样返回，:42）。
     * 说明：RealNameReviewServiceImpl.java:114 注释称「明文返回」与实现矛盾，以本 getter 为准（已脱敏）。
     */
    @Schema(description = "身份证号")
    private String id_card_no_wsh;
    /**
     * 展示含义：实名审核状态。
     * 数据来源：:123 取实体 real_name_status_wsh。
     * 计算/格式化：否，数字码原值。
     * null 可能性：非 null（DB 默认 0）。
     * 状态映射：0 未实名 / 1 待审核 / 2 已认证 / 3 已驳回；与 statusMaps.js:95-100 {@code RealNameStatus}
     * 语义一致（文案「审核中/已通过/未通过」略异）。注意 AdminRealNameReviews.vue:71-76 筛选 tab 缺 0 未实名入口。
     */
    @Schema(description = "实名状态：0-未认证 1-待审核 2-已认证 3-已驳回")
    private Integer real_name_status_wsh;
    /**
     * 展示含义：用户手机号，管理端审核时参考。
     * 数据来源：:124 明文 set（未走掩码）。
     * 计算/格式化：否（无脱敏）。
     * null 可能性：可 null。
     * 敏感提示：P2——手机号明文，但接口 {@code @PreAuthorize("hasRole('ADMIN')")} 限管理员可见；禁止将该 VO 复用至非 ADMIN 端点。
     */
    @Schema(description = "手机号")
    private String phone_wsh;
    /**
     * 展示含义：用户邮箱，管理端审核时参考。
     * 数据来源：:125 明文 set（未走掩码）。
     * 计算/格式化：否（无脱敏）。
     * null 可能性：可 null。
     * 敏感提示：P2——邮箱明文，接口限管理员可见（同上）。
     */
    @Schema(description = "邮箱")
    private String email_wsh;
    /** 展示含义：用户创建时间。数据来源：:126 取 DB created_at_wsh（FieldFill.INSERT，User.java:95）。计算/格式化：否。null：非 null（插入填充）。 */
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
    /**
     * 展示含义：审核驳回原因，审核不通过时展示给管理员。
     * 数据来源：:127 取实体 reject_reason_wsh（User.java:64-66）。
     * 计算/格式化：否。null 可能性：可为 null（通过时无原因）。
     */
    @Schema(description = "驳回原因")
    private String reject_reason_wsh;

    /**
     * 业务作用：返回身份证号的脱敏展示值，保留前 6 位与后 4 位。
     * 业务规则：长度不足 10 时原样返回，不做截断。
     * 注意事项：覆盖了 Lombok 生成的 getter，序列化结果即为脱敏值，接口不会泄露完整号码。
     */
    public String getId_card_no_wsh() {
        if (id_card_no_wsh != null && id_card_no_wsh.length() >= 10) {
            String raw = id_card_no_wsh;
            return raw.substring(0, 6) + "********" + raw.substring(raw.length() - 4);
        }
        return id_card_no_wsh;
    }
}
