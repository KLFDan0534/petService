package com.pet.system.event;

/**
 * 实名认证审核结果事件。
 * <p>
 * 由 pet-core 的实名审核服务在事务内发布，pet-business 的监听器在事务提交后
 * 给申请人创建站内通知，避免 pet-core 直接依赖业务模块的通知服务。
 *
 * @param userId     申请人用户 ID
 * @param reviewerId 审核管理员 ID
 * @param approved   true=审核通过，false=驳回
 * @param remark     驳回原因（通过时为空）
 */
public record RealNameReviewResultEvent(Long userId, Long reviewerId, boolean approved, String remark) {
}
