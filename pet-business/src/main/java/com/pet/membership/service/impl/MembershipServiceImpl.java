package com.pet.membership.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pet.common.AfterCommit;
import com.pet.common.BusinessException;
import com.pet.finance.entity.Transaction;
import com.pet.finance.mapper.TransactionMapper;
import com.pet.finance.service.AccountingService;
import com.pet.marketing.service.CouponService;
import com.pet.membership.dto.MembershipPurchaseRequestDTO;
import com.pet.membership.dto.UserMembershipDTO;
import com.pet.membership.entity.MemberPlan;
import com.pet.membership.entity.UserMembership;
import com.pet.membership.mapper.MemberPlanMapper;
import com.pet.membership.mapper.UserMembershipMapper;
import com.pet.membership.service.MembershipService;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.system.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
public class MembershipServiceImpl implements MembershipService {
    private static final String STATUS_ACTIVE = "active";
    private static final String STATUS_INACTIVE = "inactive";
    private static final String STATUS_EXPIRED = "expired";
    private static final int PLAN_ENABLED = 1;
    private static final int ACTIVATION_LOCK_SHARDS = 64;

    private final UserMembershipMapper userMembershipMapper;
    private final MemberPlanMapper memberPlanMapper;
    private final CouponService couponService;
    private final AccountingService accountingService;
    private final UserService userService;
    private final TransactionMapper transactionMapper;
    private final TransactionTemplate transactionTemplate;
    private final NotificationService notificationService;
    private final Object[] activationLocks = createLockShards();

    @Override
    @Transactional
    public UserMembershipDTO getCurrentMembership(Long userId) {
        if (userId == null) {
            throw new BusinessException(401, "用户未登录");
        }
        UserMembership membership = userMembershipMapper.selectOne(new LambdaQueryWrapper<UserMembership>()
                .eq(UserMembership::getUser_id_wsh, userId)
                .last("LIMIT 1"));
        // 无会员记录返回默认未开通状态
        if (membership == null) {
            UserMembershipDTO dto = new UserMembershipDTO();
            dto.setUser_id_wsh(userId);
            dto.setStatus_wsh(STATUS_INACTIVE);
            dto.setActive_wsh(false);
            dto.setRemaining_days_wsh(0L);
            return dto;
        }
        refreshIfExpired(membership);
        return toDTO(membership);
    }

    @Override
    public UserMembershipDTO purchase(Long userId, MembershipPurchaseRequestDTO request) {
        if (userId == null) {
            throw new BusinessException(401, "用户未登录");
        }
        if (request == null) {
            throw new BusinessException(400, "请求体不能为空");
        }
        String requestId = normalizeRequestId(request.getRequest_id_wsh());
        MemberPlan plan = requireUsablePlan(request.getPlan_id_wsh());
        userService.verifyPaymentPassword(userId, request.getPayment_password_wsh());
        // 同一用户的扣款+开通+发券串行执行，避免连点或并发重复开通
        synchronized (activationLock(userId)) {
            String idemKey = "membership-purchase:" + userId + ":" + requestId;
            // 同一 request_id 已入账说明这笔开通已经完成，直接返回当前会员状态，不重复扣款/续期/发券
            if (purchasePosted(idemKey)) {
                return getCurrentMembership(userId);
            }
            try {
                return transactionTemplate.execute(status -> doPurchase(userId, plan, idemKey));
            } catch (DuplicateKeyException e) {
                // 并发重复提交时流水唯一键冲突会整体回滚，按已开通返回
                return getCurrentMembership(userId);
            }
        }
    }

    private UserMembershipDTO doPurchase(Long userId, MemberPlan plan, String idemKey) {
        BigDecimal amount = money(plan.getPrice_wsh());
        // 零金额套餐不产生资金流水
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
            accountingService.debit(userId, amount, "membership_payment", null,
                    "membership_purchase", idemKey, idemKey + ":owner",
                    "会员余额支付 - " + plan.getName_wsh(), null);
            accountingService.credit(accountingService.systemUserId(), amount, "membership_payment", null,
                    "membership_purchase", idemKey, idemKey + ":system",
                    "会员支付进入系统暂存 - " + plan.getName_wsh());
        }
        activateMembership(userId, plan);
        return getCurrentMembership(userId);
    }

    private boolean purchasePosted(String idemKey) {
        return transactionMapper.selectCount(new LambdaQueryWrapper<Transaction>()
                .eq(Transaction::getRequest_id_wsh, idemKey + ":owner")) > 0;
    }

    private MemberPlan requireUsablePlan(Long planId) {
        if (planId == null) {
            throw new BusinessException(400, "请选择会员套餐");
        }
        MemberPlan plan = memberPlanMapper.selectById(planId);
        if (plan == null) {
            throw new BusinessException(404, "会员套餐不存在");
        }
        if (plan.getStatus_wsh() == null || plan.getStatus_wsh() != PLAN_ENABLED) {
            throw new BusinessException(400, "会员套餐已停用");
        }
        if (plan.getDuration_days_wsh() == null || plan.getDuration_days_wsh() <= 0) {
            throw new BusinessException(400, "会员套餐有效期配置错误");
        }
        couponService.requireMembershipTemplate(plan.getCoupon_template_id_wsh());
        return plan;
    }

    private void activateMembership(Long userId, MemberPlan plan) {
        UserMembership existing = userMembershipMapper.selectOne(new LambdaQueryWrapper<UserMembership>()
                .eq(UserMembership::getUser_id_wsh, userId)
                .last("LIMIT 1 FOR UPDATE"));
        LocalDateTime now = LocalDateTime.now();
        // 任一套餐续费均保留已有的剩余时间
        LocalDateTime startAt = now;
        if (existing != null
                && STATUS_ACTIVE.equals(existing.getStatus_wsh())
                && existing.getExpires_at_wsh() != null
                && existing.getExpires_at_wsh().isAfter(now)) {
            startAt = existing.getExpires_at_wsh();
        }
        LocalDateTime endAt = startAt.plusDays(plan.getDuration_days_wsh());

        UserMembership membership = existing == null ? new UserMembership() : existing;
        membership.setUser_id_wsh(userId);
        membership.setPlan_id_wsh(plan.getId_wsh());
        membership.setPlan_code_wsh(plan.getCode_wsh());
        membership.setLevel_wsh(plan.getLevel_wsh());
        membership.setStatus_wsh(STATUS_ACTIVE);
        if (membership.getStarted_at_wsh() == null || !startAt.equals(membership.getExpires_at_wsh())) {
            membership.setStarted_at_wsh(startAt);
        }
        membership.setExpires_at_wsh(endAt);
        membership.setSource_wsh("purchase");
        if (membership.getId_wsh() == null) {
            userMembershipMapper.insert(membership);
        } else {
            userMembershipMapper.updateById(membership);
        }
        // 发券失败时扣款和开通一起回滚
        couponService.grantForMembership(userId, plan.getCoupon_template_id_wsh(),
                plan.getCoupon_count_wsh() == null ? 1 : plan.getCoupon_count_wsh());
    }

    private Object activationLock(Long userId) {
        return activationLocks[Math.floorMod(Long.hashCode(userId == null ? 0L : userId), activationLocks.length)];
    }

    private static Object[] createLockShards() {
        Object[] locks = new Object[ACTIVATION_LOCK_SHARDS];
        for (int i = 0; i < locks.length; i++) {
            locks[i] = new Object();
        }
        return locks;
    }

    private String normalizeRequestId(String requestId) {
        String value = requestId == null ? null : requestId.trim();
        if (value == null || value.isEmpty()) {
            throw new BusinessException(400, "幂等请求ID不能为空");
        }
        if (value.length() > 64) {
            throw new BusinessException(400, "幂等请求ID不能超过64个字符");
        }
        return value;
    }

    private BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional
    public List<UserMembershipDTO> listMembershipsForAdmin(String status) {
        String normalizedStatus = normalizeStatusOrNull(status);
        // 查询前先批量刷新过期状态
        expireMemberships();
        return userMembershipMapper.selectList(new LambdaQueryWrapper<UserMembership>()
                        .eq(normalizedStatus != null, UserMembership::getStatus_wsh, normalizedStatus)
                        .orderByDesc(UserMembership::getUpdated_at_wsh)
                        .orderByDesc(UserMembership::getId_wsh))
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public int expireMemberships() {
        LocalDateTime now = LocalDateTime.now();
        List<UserMembership> expiredMemberships = userMembershipMapper.selectList(
                new LambdaQueryWrapper<UserMembership>()
                        .eq(UserMembership::getStatus_wsh, STATUS_ACTIVE)
                        .le(UserMembership::getExpires_at_wsh, now));
        UserMembership update = new UserMembership();
        update.setStatus_wsh(STATUS_EXPIRED);
        int updated = userMembershipMapper.update(update, new LambdaUpdateWrapper<UserMembership>()
                .eq(UserMembership::getStatus_wsh, STATUS_ACTIVE)
                .le(UserMembership::getExpires_at_wsh, now));
        if (updated > 0 && expiredMemberships != null) {
            for (UserMembership membership : expiredMemberships) {
                notifyExpired(membership.getUser_id_wsh(), membership.getId_wsh());
            }
        }
        return updated;
    }

    @Override
    public UserMembershipDTO toDTO(UserMembership membership) {
        if (membership == null) {
            return null;
        }
        UserMembershipDTO dto = new UserMembershipDTO();
        BeanUtils.copyProperties(membership, dto);
        MemberPlan plan = membership.getPlan_id_wsh() == null ? null : memberPlanMapper.selectById(membership.getPlan_id_wsh());
        if (plan != null) {
            dto.setPlan_name_wsh(plan.getName_wsh());
        }
        // 状态为 active 且未过期才算有效会员
        boolean active = STATUS_ACTIVE.equals(membership.getStatus_wsh())
                && membership.getExpires_at_wsh() != null
                && membership.getExpires_at_wsh().isAfter(LocalDateTime.now());
        dto.setActive_wsh(active);
        dto.setRemaining_days_wsh(active
                ? Math.max(0L, ChronoUnit.DAYS.between(LocalDateTime.now().toLocalDate(), membership.getExpires_at_wsh().toLocalDate()))
                : 0L);
        return dto;
    }

    private void refreshIfExpired(UserMembership membership) {
        if (membership.getId_wsh() == null
                || !STATUS_ACTIVE.equals(membership.getStatus_wsh())
                || membership.getExpires_at_wsh() == null
                || membership.getExpires_at_wsh().isAfter(LocalDateTime.now())) {
            return;
        }
        // 带 active 条件更新，避免并发重复置过期
        UserMembership update = new UserMembership();
        update.setStatus_wsh(STATUS_EXPIRED);
        int updated = userMembershipMapper.update(update, new LambdaUpdateWrapper<UserMembership>()
                .eq(UserMembership::getId_wsh, membership.getId_wsh())
                .eq(UserMembership::getStatus_wsh, STATUS_ACTIVE)
                .le(UserMembership::getExpires_at_wsh, LocalDateTime.now()));
        membership.setStatus_wsh(STATUS_EXPIRED);
        if (updated > 0) {
            notifyExpired(membership.getUser_id_wsh(), membership.getId_wsh());
        }
    }

    /** 会员到期后通知用户；通知失败不影响到期状态更新。 */
    private void notifyExpired(Long userId, Long membershipId) {
        if (userId == null) {
            return;
        }
        AfterCommit.run(() -> {
            try {
                Notification notification = new Notification();
                notification.setUser_id_wsh(userId);
                notification.setTitle_wsh("会员已到期");
                notification.setContent_wsh("您的会员已到期，续费后可继续享受会员权益。");
                notification.setType_wsh("membership");
                notification.setRelated_id_wsh(membershipId != null ? membershipId : userId);
                notification.setIs_read_wsh(0);
                notificationService.create(notification);
            } catch (Exception e) {
                log.warn("会员到期通知发送失败: userId={}, membershipId={}", userId, membershipId, e);
            }
        });
    }

    private String normalizeStatusOrNull(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String value = status.trim().toLowerCase(Locale.ROOT);
        // 仅接受白名单内的状态值
        if (!List.of(STATUS_INACTIVE, STATUS_ACTIVE, STATUS_EXPIRED, "cancelled").contains(value)) {
            throw new BusinessException(400, "不支持的会员状态");
        }
        return value;
    }
}
