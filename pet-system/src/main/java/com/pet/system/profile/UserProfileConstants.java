package com.pet.system.profile;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 【用户资料常量定义】
 *
 * 定义位置：pet-system/src/main/java/com/pet/system/profile/UserProfileConstants.java。
 * 实现形式：final class + public static final int（非 enum）。
 * DB 存储：user_wsh.real_name_status_wsh TINYINT DEFAULT 0
 * COMMENT '0-unverified 1-pending 2-verified 3-rejected'（schema.sql:19）；
 * 全项目数据库无 CHECK 约束，非法值可入库，合法性依赖 Service 前置态 if / 字段白名单隔离。
 * 合法状态全集：0 未实名 / 1 待审核 / 2 已认证 / 3 已驳回（与前端 RealNameStatus 一致）。
 * 约束等级：M（用户端 PUT /api/users/me 仅白名单复制 6 个字段，不含本字段；管理端仅走专用审核接口；
 * updateUser() 仍可从 UserVO 写入任意值，属潜在风险）。
 *
 * 业务作用：
 * 定义用户实名认证的全生命周期状态常量。
 * 实名认证是用户使用核心业务功能（下单、成为商家/看护者）的前置条件。
 *
 * 状态流转：
 * REAL_NAME_UNVERIFIED(0) — 未实名（初始状态）
 *   ↓ 用户提交认证信息
 * REAL_NAME_PENDING(1) — 待审核
 *   ├→ 管理员审核通过
 *   │  REAL_NAME_VERIFIED(2) — 已认证（可使用全部功能）
 *   └→ 管理员驳回
 *      REAL_NAME_REJECTED(3) — 驳回
 *        ↓ 用户修改信息后重新提交
 *        （回到 REAL_NAME_PENDING）
 *
 * 使用场景：
 * - User.real_name_status 字段
 * - UserProfileRequirementService.ensureAllowed() 校验
 * - RealNameReviewServiceImpl 审核操作
 *
 * 注意事项：
 * - 状态 0（未实名）与 null（从未提交）在业务上等价
 * - 状态 2（已认证）是使用高级功能的必要条件
 * - 1→2 / 1→3 审核有前置态 if 但用 updateById 整行更新，无 CAS
 * - 前端筛选 tab（AdminRealNameReviews.vue:71-76）缺 0（未实名）入口，statusMaps.js 本身 0-3 齐全
 */
@Schema(description = "用户资料常量")
public final class UserProfileConstants {
    /**
     * 值：0。业务含义：未实名（初始状态，用户从未提交过认证信息；与 null 业务等价）。
     * 触发角色：注册默认；前置状态：无；后继状态：1。前端审核筛选 tab 缺该值入口（P3）。
     */
    public static final int REAL_NAME_UNVERIFIED = 0;
    /**
     * 值：1。业务含义：待审核（用户已提交认证信息，等待管理员审核）。
     * 触发角色：用户提交（UserController.java:205-208）；前置状态：0 / 3；后继状态：2 / 3。
     */
    public static final int REAL_NAME_PENDING = 1;
    /**
     * 值：2。业务含义：已认证（审核通过，用户可正常使用平台全部功能；业务上的终态）。
     * 触发角色：管理员审核通过（RealNameReviewServiceImpl.java:69-73，前置态 if，无 CAS）；
     * 前置状态：1；后继状态：终态（业务上）。
     */
    public static final int REAL_NAME_VERIFIED = 2;
    /**
     * 值：3。业务含义：已驳回（审核未通过，需用户修改资料后重新提交）。
     * 触发角色：管理员驳回（RealNameReviewServiceImpl.java:91-95，前置态 if，无 CAS）；
     * 前置状态：1；后继状态：1（重新提交）。
     */
    public static final int REAL_NAME_REJECTED = 3;

    /**
     * 业务作用：阻止实例化，保证该类只作为常量容器使用。
     * 业务规则：常量类不允许创建实例。
     * 注意事项：实名状态取值需与数据库存量值保持一致。
     */
    private UserProfileConstants() {
    }
}
