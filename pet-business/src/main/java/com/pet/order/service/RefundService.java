package com.pet.order.service;

import com.pet.common.PageResult;
import com.pet.order.dto.RefundDTO;
import com.pet.order.entity.Refund;
import java.util.List;

/**
 * Service interface for refund operations on pet boarding orders.
 * <p>
 * Refund lifecycle: PENDING → COMPLETED (or PENDING → REJECTED); APPROVED is only an
 * internal transitional state inside the approval transaction.
 * Orders in PAID/CONFIRMED (not yet received) are refunded immediately and directly;
 * orders in RECEIVED/IN_PROGRESS (pet already handed over) enter PENDING and require
 * admin audit. When a user applies, an MQ message notifies the merchant; merchants can
 * view their refund applications and submit an appeal reason for the admin's reference.
 * Admin approval immediately completes the refund: transitions the order to REFUNDED
 * and returns funds to the owner.
 */
public interface RefundService {

    /**
     * 业务作用：获取系统中所有退款记录，用于管理后台退款审核。
     *
     * @return 全部退款记录列表
     */
    List<Refund> listAll();

    /**
     * 业务作用：分页获取全部退款记录（管理后台审核用）。
     * 业务规则：按创建时间倒序；size 限制 1~100，越界回落到 20。
     * 注意事项：只改查询方式，字段与 listAll 完全一致。
     *
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @return 分页结果
     */
    PageResult<RefundDTO> pageAll(Integer page, Integer size);

    /**
     * 业务作用：根据主人ID查询其名下所有订单的退款记录，用于主人端退款进度查看。
     *
     * @param ownerId 宠物主人用户ID
     * @return 退款记录列表
     */
    List<Refund> listByOwner(Long ownerId);

    /**
     * 业务作用：根据商家ID查询其名下订单的全部退款记录，供商家后台查看用户退款原因并提交申诉理由。
     *
     * @param merchantId 商家ID
     * @return 退款记录列表，按创建时间降序
     */
    List<Refund> listByMerchant(Long merchantId);

    /**
     * 业务作用：校验订单归属和可退款性后委托createRefund创建退款申请。
     * 业务规则：1. 仅订单主人可申请退款 2. 可退款状态：PAID/CONFIRMED/RECEIVED/IN_PROGRESS
     * 3. 未接收（PAID/CONFIRMED 且 received_at 为空）直接自动完成退款；已接收/服务中进入待管理员审核
     * 4. 不允许重复提交待审批或已通过的退款申请
     *
     * @param ownerId 宠物主人用户ID
     * @param orderId 订单ID
     * @param reason  退款原因
     * @return 创建的退款记录（直接退款为 COMPLETED，需审核为 PENDING）
     */
    Refund createRefundByOrderId(Long ownerId, Long orderId, String reason);

    /**
     * 业务作用：核心创建退款逻辑：校验可退款状态、防止重复申请、标记订单为REFUNDING、创建退款记录。
     * 调用链：
     * createRefundByOrderId/Controller
     * ↓
     * createRefund(ownerId, orderNo, reason)
     * ↓
     * 查询订单 → 校验可退款状态 → 查重(已有PENDING/APPROVED) → 乐观锁更新订单REFUNDING → insert退款记录
     * → 未接收订单自动通过并完成退款（资金退回、订单REFUNDED、MQ异步通知）
     * 业务规则：
     * 1. 可退款状态集合：PAID/CONFIRMED/RECEIVED/IN_PROGRESS
     * 2. PAID/CONFIRMED 且未接收：直接退款完成；RECEIVED/IN_PROGRESS 或已接收：PENDING 等待管理员审核
     * 3. 不允许存在未完成的退款申请（PENDING或APPROVED）
     * 4. 保存退款前的订单状态(order_status_before_refund)，用于驳回时恢复
     * 异常情况：订单不存在抛404；不可退款状态抛400；已有处理中的退款抛400。
     *
     * @param ownerId 宠物主人用户ID
     * @param orderNo 订单编号
     * @param reason  退款原因
     * @return 创建的退款记录（直接退款为 COMPLETED，需审核为 PENDING）
     */
    Refund createRefund(Long ownerId, String orderNo, String reason);

    /**
     * 业务作用：商家后台针对本店订单的待审核退款提交申诉理由，供平台管理员审核时查看。
     * 调用链：商家后台/Controller ↓ submitMerchantRejectReason(merchantId, refundId, reason)
     * 业务规则：1. 仅待审核（PENDING）退款可提交，可覆盖修改 2. 仅订单所属商家可操作
     * 3. 理由必填并 trim，不改变退款状态，最终由管理员审核决定
     * 异常情况：退款不存在404；非本店订单403；非待审核400；理由为空400。
     *
     * @param merchantId 当前商家ID
     * @param refundId   退款ID
     * @param reason     商家申诉理由
     */
    void submitMerchantRejectReason(Long merchantId, Long refundId, String reason);

    /**
     * 业务作用：管理员审核通过退款并立即完成退款。
     * 调用链：管理后台/Controller ↓ approveRefund(refundId) ↓ 查询退款 → PENDING 乐观锁置为 APPROVED
     * → 同一事务内转账（系统账户→用户余额）、退款单置 COMPLETED、订单置 REFUNDED、事务提交后 MQ 通知用户。
     * 业务规则：1. PENDING 可审核通过并立即退款 2. 历史遗留 APPROVED 记录可直接完成退款
     * 3. 其他状态不可操作 4. 任一步失败整体回滚。
     *
     * @param refundId 退款ID
     */
    void approveRefund(Long refundId);

    /**
     * 业务作用：执行已审核通过的退款，从系统账户向宠物主人转账退款金额。 完成后订单状态转为REFUNDED。
     * 新流程中管理员通过退款时已由 approveRefund 同一事务内完成，本方法仅保留给历史遗留的 approved 记录。
     * 调用链：
     * 管理后台/Controller
     * ↓
     * completeRefund(refundId)
     * ↓
     * 查询退款 → 校验状态/订单 → accountingService.transfer(退款转账)
     * → 乐观锁更新退款COMPLETED → 乐观锁更新订单REFUNDED
     * 业务规则：1. 仅APPROVED状态可完成退款 2. 已完成的订单（COMPLETED）不支持退款 3. 订单必须处于REFUNDING状态 4. 全额退款
     *
     * @param refundId 退款ID
     */
    void completeRefund(Long refundId);

    /**
     * 业务作用：管理员驳回退款的PENDING申请，驳回后订单状态恢复到退款前的状态。
     * 调用链：管理后台/Controller ↓ rejectRefund(refundId, reason) ↓ 查询退款 → 乐观锁更新退款REJECTED + 落驳回原因 → 恢复订单为退款前状态 → 站内信告知用户
     * 业务规则：1. 仅PENDING状态可驳回 2. 驳回原因必填，落库并随站内信发给用户 3. 驳回后自动恢复订单状态（从REFUNDING恢复到退款前状态，支持PAID/CONFIRMED/RECEIVED/IN_PROGRESS） 4. 恢复状态取 refund.order_status_before_refund
     *
     * @param refundId 退款ID
     * @param reason   驳回原因，必填
     */
    void rejectRefund(Long refundId, String reason);

    /**
     * 【退款实体转DTO】
     *
     * 业务作用：
     * 将退款实体映射为退款DTO。
     *
     * @param entity 退款实体，可为null
     * @return 退款DTO
     */
    RefundDTO toDTO(Refund entity);
}
