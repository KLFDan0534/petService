package com.pet.membership.service;

import com.pet.membership.dto.MembershipPurchaseRequestDTO;
import com.pet.membership.dto.UserMembershipDTO;
import com.pet.membership.entity.UserMembership;

import java.util.List;

/**
 * 【业务模块】会员管理
 * 业务作用：提供用户会员状态查询、管理端列表查询、会员到期自动过期处理，
 * 以及余额支付直接开通/续费会员（会员订单已下线，不再先建订单）。
 * 会员与套餐（MemberPlan）关联，包含有效期与状态。
 */
public interface MembershipService {
    /**
     * 获取当前会员信息
     *
     * 业务作用：获取指定用户的当前会员信息。 如果用户无会员记录，返回默认的 inactive 状态 DTO。 如果会员已过期，自动刷新状态后再返回。
     * 业务规则：用户无会员时返回默认 inactive DTO（never null）；会员过期时自动刷新状态。
     * 异常情况：用户ID为空抛 BusinessException(401)。
     * 注意事项：自动触发过期刷新，保证返回的会员状态实时准确。
     *
     * @param userId 用户 ID
     * @return 当前会员 DTO（never null）
     */
    UserMembershipDTO getCurrentMembership(Long userId);

    /**
     * 管理端查询会员列表
     *
     * 业务作用：按状态筛选查询会员记录（管理员用）。 查询前先自动执行过期处理。
     * 业务规则：支持 active/inactive/expired 筛选；查询前自动过期。
     * 异常情况：不支持的状态值抛 BusinessException(400)。
     *
     * @param status 可选筛选条件：active/inactive/expired，null 查全部
     * @return 会员 DTO 列表
     */
    List<UserMembershipDTO> listMembershipsForAdmin(String status);

    /**
     * 批量过期会员
     *
     * 业务作用：将所有已过期的活跃会员标记为 expired。 由定时任务定时调用。
     * 业务规则：仅处理状态为 active、过期时间在当前的会员。
     * 注意事项：支持定时任务和内部调用。
     *
     * @return 过期的会员数量
     */
    int expireMemberships();

    /**
     * 余额支付开通/续费会员
     *
     * 业务作用：用户选定套餐并输入支付密码后，直接扣余额、开通或续期会员、发放赠券，
     * 不再生成会员订单记录。
     * 业务规则：校验套餐启用、支付密码；续费从当前到期日顺延；同一 request_id 重复提交只生效一次；
     * 扣款与开通、发券在同一事务内，失败整体回滚。
     * 异常情况：未登录抛 401；套餐不存在/停用抛 404/400；支付密码错误或余额不足抛 400。
     *
     * @param userId  购买用户 ID
     * @param request 开通请求（套餐ID、支付密码、幂等请求ID）
     * @return 开通/续费后的会员状态 DTO
     */
    UserMembershipDTO purchase(Long userId, MembershipPurchaseRequestDTO request);

    /**
     * 会员实体转 DTO
     *
     * 业务作用：将会员实体转换为 DTO，关联套餐名称和有效期。
     * 业务规则：入参为 null 时返回 null。
     * 注意事项：包含剩余天数和有效状态计算。
     *
     * @param membership 会员实体
     * @return 会员 DTO
     */
    UserMembershipDTO toDTO(UserMembership membership);
}
