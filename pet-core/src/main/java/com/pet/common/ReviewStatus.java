package com.pet.common;

/**
 * 【内容/评价审核状态常量定义】
 *
 * 定义位置：pet-common/src/main/java/com/pet/common/ReviewStatus.java。
 * 实现形式：final class + public static final String（非 enum）。
 * DB 存储：content_review_wsh.status_wsh VARCHAR(20) DEFAULT 'pending'；全项目数据库无 CHECK 约束，
 * 非法值可入库，合法性依赖 Java 层常量与 Service 前置态判断。
 * 合法状态全集：pending / approved / rejected（共 3 个，与前端 ReviewStatus 映射一致）。
 *
 * 业务作用：
 * 定义内容举报/评价审核流程的统一字符串状态常量；源码使用处为
 * ContentReviewServiceImpl.java:86、99、114。
 *
 * 状态流转：
 * pending（待审核）
 *   ├→ approved（审核通过，逻辑终态）
 *   └→ rejected（审核驳回，逻辑终态）
 *
 * 【复核后更正 · 旧注释与实际实现不符】
 * 旧版本注释声称 User.real_name_status、Merchant.status、Keeper.status、Qualification.status
 * 共用本套字符串值，与实现脱节：前两者为 int / int enum（StatusCode、UserProfileConstants），
 * 资质审核为独立私有 String 常量，且 rating_wsh 表没有 status_wsh 列。
 * 本类实际仅用于 content_review_wsh.status_wsh；其他审核域不得据此推断取值。
 *
 * 看护者状态三方语义分裂（P1）：DB COMMENT（schema.sql:116）写 0=offline，
 * 与代码 0=待审核（StatusCode.KEEPER_PENDING）冲突；前端拆成 KeeperReviewStatus/KeeperOnlineStatus
 * 两张表仍缺 5（辞职）/6（终止）映射，AdminKeepers.vue 把 3/4/5/6 都显示为"已通过"。
 *
 * 注意事项：
 * - ContentReviewServiceImpl.approve()/reject() 无前置态判断、无 CAS，可对已终态记录反复改写并并发覆盖。
 * - AdminReviews.vue 的审核对象究竟是 content_review 还是 rating：UNKNOWN，需业务确认。
 */
public final class ReviewStatus {
    /**
     * 业务作用：阻止实例化，保证该类只作为审核状态常量容器使用。
     * 业务规则：常量类不允许创建实例。
     * 注意事项：商家、看护者、实名审核共用同一套状态取值。
     */
    private ReviewStatus() {}
    /**
     * 值：pending。业务含义：待审核（举报触发，ContentReviewServiceImpl.java:86）。
     * 触发角色：用户举报；前置状态：无；后继状态：approved / rejected。
     */
    public static final String PENDING = "pending";
    /**
     * 值：approved。业务含义：审核通过（逻辑终态）。
     * 触发角色：审核员（ContentReviewServiceImpl.java:99）；前置状态：逻辑上 pending；
     * 后继状态：终态，但代码无前置态判断 / CAS，可被反复改写。
     */
    public static final String APPROVED = "approved";
    /**
     * 值：rejected。业务含义：审核驳回（逻辑终态）。
     * 触发角色：审核员（ContentReviewServiceImpl.java:114）；前置状态：逻辑上 pending；
     * 后继状态：终态，但代码无前置态判断 / CAS，可被反复改写。
     */
    public static final String REJECTED = "rejected";
}
