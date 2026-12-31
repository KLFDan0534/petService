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
 * 退款由用户发起：未接收订单直接退款，已接收/服务中订单由管理员审核（商家可提交申诉理由）。
 *
 * 状态流转：
 * pending（退款申请中）
 *   ├→ completed（管理员通过并立即退款 / 未送达自动退款，资金已退回）
 *   └→ rejected（审核拒绝）
 * approved（已通过）仅作为同一事务内的过渡态存在，不再作为独立可停留状态；
 * 保留常量用于兼容历史遗留的 approved 记录。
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
     * 触发角色：用户；前置状态：无；后继状态：completed / rejected（approved 仅为事务内过渡态）。
     */
    public static final String PENDING = "pending";
    /**
     * 值：approved。业务含义：审核通过（同一事务内的过渡态，紧接着由 completeApprovedRefund 置为 completed）。
     * 触发角色：管理员审核通过，或未接收订单直接退款自动通过（CAS WHERE status=pending）；
     * 前置状态：pending；后继状态：completed。历史遗留的 approved 记录可通过通过/完成接口继续退款。
     */
    public static final String APPROVED = "approved";
    /**
     * 值：completed。业务含义：退款完成，资金已退回（同时把订单 refunding → refunded），并发送 MQ 异步通知。
     * 触发角色：未接收订单直接退款自动完成，或管理员通过退款（approveRefund 同事务完成）；
     * 前置状态：pending / approved；后继状态：终态。
     */
    public static final String COMPLETED = "completed";
    /**
     * 值：rejected。业务含义：管理员审核拒绝（订单同步回退 refunding → 退款前状态）。
     * 触发角色：管理员（商家仅提交申诉理由供审核参考）；前置状态：pending；后继状态：终态。
     */
    public static final String REJECTED = "rejected";
}
