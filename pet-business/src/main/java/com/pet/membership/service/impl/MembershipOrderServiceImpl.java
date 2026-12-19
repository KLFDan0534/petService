package com.pet.membership.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.common.BusinessException;
import com.pet.marketing.service.CouponService;
import com.pet.finance.service.AccountingService;
import com.pet.membership.dto.MembershipOrderCreateRequestDTO;
import com.pet.membership.dto.MembershipOrderDTO;
import com.pet.membership.entity.MemberPlan;
import com.pet.membership.entity.MembershipOrder;
import com.pet.membership.entity.UserMembership;
import com.pet.membership.mapper.MemberPlanMapper;
import com.pet.membership.mapper.MembershipOrderMapper;
import com.pet.membership.mapper.UserMembershipMapper;
import com.pet.membership.service.MembershipOrderService;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class MembershipOrderServiceImpl implements MembershipOrderService {
    private static final int PLAN_ENABLED = 1;
    private static final String METHOD_BALANCE = "balance";
    private static final String METHOD_WECHAT = "wechat";
    private static final String METHOD_ALIPAY = "alipay";
    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_PAID = "paid";
    private static final String STATUS_CANCELLED = "cancelled";
    private static final List<String> SUPPORTED_PAY_METHODS = List.of(METHOD_BALANCE, METHOD_WECHAT, METHOD_ALIPAY);
    private static final int ACTIVATION_LOCK_SHARDS = 64;

    private final MembershipOrderMapper membershipOrderMapper;
    private final MemberPlanMapper memberPlanMapper;
    private final UserMembershipMapper userMembershipMapper;
    private final CouponService couponService;
    private final AccountingService accountingService;
    private final ObjectMapper objectMapper;
    private final Object[] activationLocks = createLockShards();

    public MembershipOrderServiceImpl(MembershipOrderMapper membershipOrderMapper,
                                      MemberPlanMapper memberPlanMapper,
                                      UserMembershipMapper userMembershipMapper,
                                      CouponService couponService,
                                      AccountingService accountingService,
                                      ObjectMapper objectMapper) {
        this.membershipOrderMapper = membershipOrderMapper;
        this.memberPlanMapper = memberPlanMapper;
        this.userMembershipMapper = userMembershipMapper;
        this.couponService = couponService;
        this.accountingService = accountingService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    @Override
    public MembershipOrderDTO createOrder(Long userId, MembershipOrderCreateRequestDTO request) {
        if (userId == null) {
            throw new BusinessException(401, "用户未登录");
        }
        if (request == null) {
            throw new BusinessException(400, "请求体不能为空");
        }
        String requestId = normalizeRequestId(request.getRequest_id_wsh());
        // 幂等预检：同一请求ID直接复用旧订单
        MembershipOrder existing = findByRequestId(requestId);
        if (existing != null) {
            if (!Objects.equals(existing.getUser_id_wsh(), userId)) {
                throw new BusinessException(403, "无权访问该会员订单");
            }
            return toDTO(existing);
        }

        String payMethod = normalizePayMethod(request.getPay_method_wsh());
        MemberPlan plan = requireUsablePlan(request.getPlan_id_wsh(), request.getPlan_code_wsh());
        requireNoConflictingPendingOrder(userId, plan);
        LocalDateTime startAt = resolveStartAt(userId);
        LocalDateTime endAt = startAt.plusDays(plan.getDuration_days_wsh());

        MembershipOrder order = new MembershipOrder();
        order.setOrder_no_wsh(generateOrderNo());
        order.setUser_id_wsh(userId);
        order.setPlan_id_wsh(plan.getId_wsh());
        order.setPlan_code_wsh(plan.getCode_wsh());
        order.setAmount_wsh(money(plan.getPrice_wsh()));
        order.setPay_method_wsh(payMethod);
        order.setStatus_wsh(STATUS_PENDING);
        order.setMembership_start_at_wsh(startAt);
        order.setMembership_end_at_wsh(endAt);
        order.setRequest_id_wsh(requestId);
        order.setPlan_snapshot_wsh(toPlanSnapshot(plan));
        order.setRemark_wsh(trimToNull(request.getRemark_wsh()));
        try {
            membershipOrderMapper.insert(order);
        // 唯一索引冲突时回查，兼容并发重复提交
        } catch (DuplicateKeyException e) {
            MembershipOrder duplicate = findByRequestId(requestId);
            if (duplicate != null && Objects.equals(duplicate.getUser_id_wsh(), userId)) {
                return toDTO(duplicate);
            }
            throw new BusinessException(400, "会员订单请求已被占用");
        }
        return toDTO(order);
    }

    @Override
    public List<MembershipOrderDTO> listMyOrders(Long userId) {
        return membershipOrderMapper.selectList(new LambdaQueryWrapper<MembershipOrder>()
                        .eq(MembershipOrder::getUser_id_wsh, userId)
                        .orderByDesc(MembershipOrder::getCreated_at_wsh)
                        .orderByDesc(MembershipOrder::getId_wsh))
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    public List<MembershipOrderDTO> listOrdersForAdmin(String status) {
        String normalizedStatus = normalizeStatusOrNull(status);
        return membershipOrderMapper.selectList(new LambdaQueryWrapper<MembershipOrder>()
                        .eq(normalizedStatus != null, MembershipOrder::getStatus_wsh, normalizedStatus)
                        .orderByDesc(MembershipOrder::getCreated_at_wsh)
                        .orderByDesc(MembershipOrder::getId_wsh))
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    public MembershipOrderDTO getMyOrder(Long userId, String orderNo) {
        MembershipOrder order = requireOrderByNo(orderNo);
        if (!Objects.equals(order.getUser_id_wsh(), userId)) {
            throw new BusinessException(403, "无权访问该会员订单");
        }
        return toDTO(order);
    }

    @Transactional
    @Override
    public MembershipOrderDTO cancelPendingOrder(Long userId, String orderNo) {
        MembershipOrder order = requireOrderByNo(orderNo);
        if (!Objects.equals(order.getUser_id_wsh(), userId)) {
            throw new BusinessException(403, "无权取消该会员订单");
        }
        if (!STATUS_PENDING.equals(order.getStatus_wsh())) {
            throw new BusinessException(400, "当前会员订单状态不可取消");
        }
        MembershipOrder update = new MembershipOrder();
        update.setStatus_wsh(STATUS_CANCELLED);
        int updated = membershipOrderMapper.update(update, new LambdaUpdateWrapper<MembershipOrder>()
                .eq(MembershipOrder::getId_wsh, order.getId_wsh())
                .eq(MembershipOrder::getStatus_wsh, STATUS_PENDING));
        // 乐观锁失败说明状态已被并发修改
        if (updated == 0) {
            throw new BusinessException(400, "会员订单状态已变化，请刷新后重试");
        }
        order.setStatus_wsh(STATUS_CANCELLED);
        return toDTO(order);
    }

    @Transactional
    @Override
    public MembershipOrderDTO payOrder(Long userId, String orderNo) {
        MembershipOrder order = requireOrderByNo(orderNo);
        if (!Objects.equals(order.getUser_id_wsh(), userId)) {
            throw new BusinessException(403, "无权支付该会员订单");
        }
        return payOrderInternal(order, false);
    }

    @Transactional
    @Override
    public MembershipOrderDTO confirmPaidForAdmin(Long operatorId, String orderNo) {
        MembershipOrder order = requireOrderByNo(orderNo);
        return payOrderInternal(order, true);
    }

    @Override
    public MembershipOrderDTO toDTO(MembershipOrder order) {
        if (order == null) {
            return null;
        }
        MembershipOrderDTO dto = new MembershipOrderDTO();
        BeanUtils.copyProperties(order, dto);
        applySnapshot(dto, order.getPlan_snapshot_wsh());
        return dto;
    }

    private MemberPlan requireUsablePlan(Long planId, String planCode) {
        MemberPlan plan = null;
        if (planId != null) {
            plan = memberPlanMapper.selectById(planId);
        } else if (planCode != null && !planCode.isBlank()) {
            plan = memberPlanMapper.selectOne(new LambdaQueryWrapper<MemberPlan>()
                    .eq(MemberPlan::getCode_wsh, planCode.trim().toUpperCase(Locale.ROOT))
                    .last("LIMIT 1"));
        }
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

    private MembershipOrderDTO payOrderInternal(MembershipOrder order, boolean adminOperation) {
        // 已支付订单只返回原结果，不重复扣款、续期或发券
        if (STATUS_PAID.equals(order.getStatus_wsh())) {
            return toDTO(order);
        }
        if (!STATUS_PENDING.equals(order.getStatus_wsh())) {
            throw new BusinessException(400, "当前会员订单状态不可支付");
        }
        // 管理员确认跳过余额扣款
        if (!adminOperation) {
            ensureUserPayableMethod(order.getPay_method_wsh());
        }
        LocalDateTime paidAt = LocalDateTime.now();
        MembershipOrder update = new MembershipOrder();
        update.setStatus_wsh(STATUS_PAID);
        update.setPaid_at_wsh(paidAt);
        int updated = membershipOrderMapper.update(update, new LambdaUpdateWrapper<MembershipOrder>()
                .eq(MembershipOrder::getId_wsh, order.getId_wsh())
                .eq(MembershipOrder::getStatus_wsh, STATUS_PENDING));
        // 并发下已被他人支付时按已支付处理
        if (updated == 0) {
            MembershipOrder latest = membershipOrderMapper.selectById(order.getId_wsh());
            if (latest != null && STATUS_PAID.equals(latest.getStatus_wsh())) {
                return toDTO(latest);
            }
            throw new BusinessException(400, "会员订单状态已变化，请刷新后重试");
        }
        if (!adminOperation) {
            settleBalancePayment(order);
        }
        order.setStatus_wsh(STATUS_PAID);
        order.setPaid_at_wsh(paidAt);
        activateMembership(order, adminOperation);
        return toDTO(order);
    }

    private void activateMembership(MembershipOrder order, boolean adminOperation) {
        synchronized (activationLock(order.getUser_id_wsh())) {
            activateMembershipLocked(order, adminOperation);
        }
    }

    private void activateMembershipLocked(MembershipOrder order, boolean adminOperation) {
        UserMembership existing = userMembershipMapper.selectOne(new LambdaQueryWrapper<UserMembership>()
                .eq(UserMembership::getUser_id_wsh, order.getUser_id_wsh())
                .last("LIMIT 1 FOR UPDATE"));
        MemberPlan plan = memberPlanMapper.selectById(order.getPlan_id_wsh());
        if (plan == null) {
            throw new BusinessException(400, "会员套餐不存在");
        }
        // 升级前的待支付订单没有赠券字段，沿用迁移后的套餐配置。
        JsonNode snapshot = readPlanSnapshot(order.getPlan_snapshot_wsh());
        long templateId = snapshot.path("coupon_template_id_wsh").asLong(plan.getCoupon_template_id_wsh());
        int count = snapshot.path("coupon_count_wsh").asInt(plan.getCoupon_count_wsh());
        ActivationPeriod period = resolveActivationPeriod(order, plan, existing);
        UserMembership membership = existing == null ? new UserMembership() : existing;
        membership.setUser_id_wsh(order.getUser_id_wsh());
        membership.setPlan_id_wsh(order.getPlan_id_wsh());
        membership.setPlan_code_wsh(order.getPlan_code_wsh());
        membership.setLevel_wsh(snapshot.path("level_wsh").asInt(plan.getLevel_wsh()));
        membership.setStatus_wsh("active");
        if (membership.getStarted_at_wsh() == null || !period.startAt().equals(membership.getExpires_at_wsh())) {
            membership.setStarted_at_wsh(period.startAt());
        }
        membership.setExpires_at_wsh(period.endAt());
        membership.setSource_wsh(adminOperation ? "admin_confirm" : "purchase");
        membership.setLast_order_id_wsh(order.getId_wsh());
        if (membership.getId_wsh() == null) {
            userMembershipMapper.insert(membership);
        } else {
            userMembershipMapper.updateById(membership);
        }

        // 有效期有变化时回写订单，保持两边一致
        if (!Objects.equals(order.getMembership_start_at_wsh(), period.startAt())
                || !Objects.equals(order.getMembership_end_at_wsh(), period.endAt())) {
            MembershipOrder orderUpdate = new MembershipOrder();
            orderUpdate.setId_wsh(order.getId_wsh());
            orderUpdate.setMembership_start_at_wsh(period.startAt());
            orderUpdate.setMembership_end_at_wsh(period.endAt());
            membershipOrderMapper.updateById(orderUpdate);
            order.setMembership_start_at_wsh(period.startAt());
            order.setMembership_end_at_wsh(period.endAt());
        }

        // 仅首次 pending → paid 的事务发券。发券失败时支付和开通一起回滚。
        couponService.grantForMembership(order.getUser_id_wsh(), templateId, count);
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

    private ActivationPeriod resolveActivationPeriod(MembershipOrder order, MemberPlan plan, UserMembership existing) {
        LocalDateTime now = LocalDateTime.now();
        long durationDays = resolveDurationDays(order, plan);
        LocalDateTime startAt = now;
        // 任一套餐续费均保留已有的剩余时间
        if (existing != null
                && "active".equals(existing.getStatus_wsh())
                && existing.getExpires_at_wsh() != null
                && existing.getExpires_at_wsh().isAfter(now)) {
            startAt = existing.getExpires_at_wsh();
        }
        return new ActivationPeriod(startAt, startAt.plusDays(durationDays));
    }

    private void requireNoConflictingPendingOrder(Long userId, MemberPlan plan) {
        List<MembershipOrder> pending = membershipOrderMapper.selectList(new LambdaQueryWrapper<MembershipOrder>()
                .eq(MembershipOrder::getUser_id_wsh, userId)
                .eq(MembershipOrder::getStatus_wsh, STATUS_PENDING));
        for (MembershipOrder order : pending) {
            if (!Objects.equals(order.getPlan_id_wsh(), plan.getId_wsh())) {
                throw new BusinessException(400, "你有其他套餐的待支付会员订单，请先支付或取消后再下单");
            }
        }
    }

    private long resolveDurationDays(MembershipOrder order, MemberPlan plan) {
        // 优先按订单已定有效期计算天数
        if (order.getMembership_start_at_wsh() != null
                && order.getMembership_end_at_wsh() != null
                && order.getMembership_end_at_wsh().isAfter(order.getMembership_start_at_wsh())) {
            return Math.max(1L, ChronoUnit.DAYS.between(
                    order.getMembership_start_at_wsh().toLocalDate(),
                    order.getMembership_end_at_wsh().toLocalDate()));
        }
        if (plan != null && plan.getDuration_days_wsh() != null && plan.getDuration_days_wsh() > 0) {
            return plan.getDuration_days_wsh();
        }
        return 1L;
    }

    private JsonNode readPlanSnapshot(String raw) {
        if (raw == null || raw.isBlank()) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(raw);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new BusinessException(400, "会员订单套餐快照无效");
        }
    }

    private LocalDateTime resolveStartAt(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        UserMembership membership = userMembershipMapper.selectOne(new LambdaQueryWrapper<UserMembership>()
                .eq(UserMembership::getUser_id_wsh, userId)
                .eq(UserMembership::getStatus_wsh, "active")
                .gt(UserMembership::getExpires_at_wsh, now)
                .orderByDesc(UserMembership::getExpires_at_wsh)
                .last("LIMIT 1"));
        if (membership != null) {
            return membership.getExpires_at_wsh();
        }
        return now;
    }

    private MembershipOrder requireOrderByNo(String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BusinessException(400, "会员订单号不能为空");
        }
        MembershipOrder order = membershipOrderMapper.selectOne(new LambdaQueryWrapper<MembershipOrder>()
                .eq(MembershipOrder::getOrder_no_wsh, orderNo.trim())
                .last("LIMIT 1"));
        if (order == null) {
            throw new BusinessException(404, "会员订单不存在");
        }
        return order;
    }

    private MembershipOrder findByRequestId(String requestId) {
        return membershipOrderMapper.selectOne(new LambdaQueryWrapper<MembershipOrder>()
                .eq(MembershipOrder::getRequest_id_wsh, requestId)
                .last("LIMIT 1"));
    }

    private String toPlanSnapshot(MemberPlan plan) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("plan_id_wsh", plan.getId_wsh());
        data.put("plan_code_wsh", plan.getCode_wsh());
        data.put("plan_name_wsh", plan.getName_wsh());
        data.put("level_wsh", plan.getLevel_wsh());
        data.put("price_wsh", money(plan.getPrice_wsh()));
        data.put("duration_days_wsh", plan.getDuration_days_wsh());
        data.put("coupon_template_id_wsh", plan.getCoupon_template_id_wsh());
        data.put("coupon_count_wsh", plan.getCoupon_count_wsh());
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            throw new BusinessException(500, "无法保存会员套餐快照");
        }
    }

    private void applySnapshot(MembershipOrderDTO dto, String snapshot) {
        if (snapshot == null || snapshot.isBlank()) {
            return;
        }
        try {
            JsonNode node = objectMapper.readTree(snapshot);
            JsonNode name = node.get("plan_name_wsh");
            if (name != null && !name.isNull()) {
                dto.setPlan_name_wsh(name.asText());
            }
            JsonNode level = node.get("level_wsh");
            if (level != null && level.canConvertToInt()) {
                dto.setLevel_wsh(level.asInt());
            }
        } catch (Exception ignored) {
        }
    }

    private String normalizeRequestId(String requestId) {
        String value = trimToNull(requestId);
        if (value == null) {
            throw new BusinessException(400, "幂等请求ID不能为空");
        }
        if (value.length() > 120) {
            throw new BusinessException(400, "幂等请求ID不能超过120个字符");
        }
        return value;
    }

    private String normalizePayMethod(String method) {
        // 未指定支付方式时默认余额支付
        String value = method == null || method.isBlank() ? METHOD_BALANCE : method.trim().toLowerCase(Locale.ROOT);
        if ("mock".equals(value)) {
            throw new BusinessException(400, "模拟支付已停用");
        }
        if (!SUPPORTED_PAY_METHODS.contains(value)) {
            throw new BusinessException(400, "不支持的支付方式");
        }
        return value;
    }

    private void ensureUserPayableMethod(String method) {
        // 目前仅放行余额支付
        if (METHOD_BALANCE.equals(method)) {
            return;
        }
        if ("mock".equals(method)) {
            throw new BusinessException(400, "模拟支付已停用");
        }
        throw new BusinessException(400, "该支付方式需等待支付平台确认");
    }

    private void settleBalancePayment(MembershipOrder order) {
        BigDecimal amount = money(order.getAmount_wsh());
        // 零金额订单不产生资金流水
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        String businessId = String.valueOf(order.getId_wsh());
        String requestId = "membership-payment:" + businessId;
        accountingService.debit(order.getUser_id_wsh(), amount, "membership_payment", null,
                "membership_order", businessId, requestId + ":owner", "会员余额支付 - " + order.getOrder_no_wsh(), null);
        accountingService.credit(accountingService.systemUserId(), amount, "membership_payment", null,
                "membership_order", businessId, requestId + ":system", "会员支付进入系统暂存 - " + order.getOrder_no_wsh());
    }

    private String normalizeStatusOrNull(String status) {
        String value = trimToNull(status);
        if (value == null) {
            return null;
        }
        if (!List.of(STATUS_PENDING, "paid", STATUS_CANCELLED, "refunded").contains(value)) {
            throw new BusinessException(400, "不支持的会员订单状态");
        }
        return value;
    }

    private BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    private String generateOrderNo() {
        return "MO" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now())
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private record ActivationPeriod(LocalDateTime startAt, LocalDateTime endAt) {
    }
}
