package com.pet.common;

/**
 * 【退款状态常量定义】
 *
 * 定义位置：pet-common/src/main/java/com/pet/common/RefundStatus.java。
 * 实现形式：final class + public static final String（非 enum）。
 * DB 存储：refund_wsh.status_wsh VARCHAR(20) DEFAULT 'pending'；全项目数据库无 CHECK 约束，
 * 非法值可入库，合法性依赖 Java 层常量与 Service 前置态判断 / CAS。
 * 合法状态全集：pending / approved / completed / rejected（共 4 个，与 DB COMMENT 及前端映射一致）。
 * 约束等级：S（写入使用常量，审核接口带前置态判断 + CAS）。
 *
 * 业务作用：
 * 定义退款申请的生命周期状态。
 * 退款由用户发起，经商家/管理员审核后完成退款。
 *
 * 状态流转：
 * pending（退款申请中）
 *   ├→ approved（审核通过）→ completed（退款完成，资金已退回）
 *   └→ rejected（审核拒绝）
 *
 * 注意事项：
 * - 退款完成后，订单状态变更为 refunded
 * - 退款流程涉及钱包余额变动，需要事务一致性保证
 */
public final class RefundStatus {
    /**
     * 业务作用：阻止实例化，保证该类只作为退款状态常量容器使用。
     * 业务规则：常量类不允许创建实例。
     * 注意事项：状态值需与订单 refunding / refunded 流转保持一致。
     */
    private RefundStatus() {}
    /**
     * 值：pending。业务含义：退款申请中（用户提交退款申请，RefundServiceImpl.java:213 创建）。
     * 触发角色：用户；前置状态：无；后继状态：approved / rejected。
     */
    public static final String PENDING = "pending";
    /**
     * 值：approved。业务含义：审核通过，等待财务处理。
     * 触发角色：商家 / 管理员（RefundServiceImpl.java:231-243，CAS WHERE status=pending）；
     * 前置状态：pending；后继状态：completed。
     */
    public static final String APPROVED = "approved";
    /**
     * 值：completed。业务含义：退款完成，资金已退回（同时把订单 refunding → refunded）。
     * 触发角色：财务（RefundServiceImpl.java:263-323）；前置状态：approved；后继状态：终态。
     */
    public static final String COMPLETED = "completed";
    /**
     * 值：rejected。业务含义：审核拒绝（订单同步回退 refunding → paid/confirmed）。
     * 触发角色：商家 / 管理员（RefundServiceImpl.java:372-397）；前置状态：pending；后继状态：终态。
     */
    public static final String REJECTED = "rejected";
}
