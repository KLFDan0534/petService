package com.pet.membership.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pet.marketing.service.CouponService;
import com.pet.marketing.entity.CouponTemplate;
import com.pet.common.BusinessException;
import com.pet.membership.dto.MemberPlanCreateRequestDTO;
import com.pet.membership.dto.MemberPlanDTO;
import com.pet.membership.dto.MemberPlanUpdateRequestDTO;
import com.pet.membership.entity.MemberPlan;
import com.pet.membership.entity.MembershipOrder;
import com.pet.membership.entity.UserMembership;
import com.pet.membership.mapper.MemberPlanMapper;
import com.pet.membership.mapper.MembershipOrderMapper;
import com.pet.membership.mapper.UserMembershipMapper;
import com.pet.membership.service.MemberPlanService;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class MemberPlanServiceImpl implements MemberPlanService {
    private static final int STATUS_DISABLED = 0;
    private static final int STATUS_ENABLED = 1;
    private static final Pattern PLAN_CODE_PATTERN = Pattern.compile("[A-Z0-9_]{2,50}");

    private final MemberPlanMapper memberPlanMapper;
    private final UserMembershipMapper userMembershipMapper;
    private final MembershipOrderMapper membershipOrderMapper;
    private final CouponService couponService;

    public MemberPlanServiceImpl(MemberPlanMapper memberPlanMapper,
                                 UserMembershipMapper userMembershipMapper,
                                 MembershipOrderMapper membershipOrderMapper,
                                 CouponService couponService) {
        this.memberPlanMapper = memberPlanMapper;
        this.userMembershipMapper = userMembershipMapper;
        this.membershipOrderMapper = membershipOrderMapper;
        this.couponService = couponService;
    }

    @Override
    public List<MemberPlanDTO> listPlans(Integer status, boolean activeOnly) {
        // activeOnly 时忽略显式状态过滤
        LambdaQueryWrapper<MemberPlan> wrapper = new LambdaQueryWrapper<MemberPlan>()
                .eq(activeOnly, MemberPlan::getStatus_wsh, STATUS_ENABLED)
                .eq(!activeOnly && status != null, MemberPlan::getStatus_wsh, status != null ? normalizeStatus(status) : null)
                .orderByAsc(MemberPlan::getSort_order_wsh)
                .orderByAsc(MemberPlan::getLevel_wsh)
                .orderByDesc(MemberPlan::getId_wsh);
        return memberPlanMapper.selectList(wrapper).stream().map(this::toDTO)
                .filter(dto -> !activeOnly || dto.getCoupon_amount_wsh() != null).toList();
    }

    @Override
    public MemberPlanDTO getPlan(Long id) {
        return toDTO(requirePlan(id));
    }

    @Transactional
    @Override
    public MemberPlanDTO createPlan(MemberPlanCreateRequestDTO request) {
        if (request == null) {
            throw new BusinessException(400, "Member plan request cannot be empty");
        }
        MemberPlan plan = new MemberPlan();
        plan.setCode_wsh(normalizeCode(request.getCode_wsh()));
        ensureCodeAvailable(plan.getCode_wsh(), null);
        plan.setName_wsh(normalizeName(request.getName_wsh()));
        plan.setLevel_wsh(positiveInteger(request.getLevel_wsh(), "Plan level must be greater than zero"));
        plan.setPrice_wsh(money(request.getPrice_wsh(), "Plan price cannot be empty"));
        plan.setDuration_days_wsh(positiveInteger(request.getDuration_days_wsh(), "Plan duration must be greater than zero"));
        plan.setCoupon_count_wsh(couponCount(request.getCoupon_count_wsh()));
        couponService.requireMembershipTemplate(request.getCoupon_template_id_wsh());
        plan.setCoupon_template_id_wsh(request.getCoupon_template_id_wsh());
        plan.setStatus_wsh(request.getStatus_wsh() == null ? STATUS_ENABLED : normalizeStatus(request.getStatus_wsh()));
        plan.setSort_order_wsh(request.getSort_order_wsh() == null ? 0 : request.getSort_order_wsh());
        plan.setRemark_wsh(trimToNull(request.getRemark_wsh()));
        // 并发下靠唯一索引兜底重复编码
        try {
            memberPlanMapper.insert(plan);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, "Member plan code already exists");
        }
        return toDTO(plan);
    }

    @Transactional
    @Override
    public MemberPlanDTO updatePlan(Long id, MemberPlanUpdateRequestDTO request) {
        if (request == null) {
            throw new BusinessException(400, "Member plan request cannot be empty");
        }
        MemberPlan plan = requirePlan(id);
        // 改编码前重新校验唯一性
        if (request.getCode_wsh() != null) {
            String code = normalizeCode(request.getCode_wsh());
            ensureCodeAvailable(code, id);
            plan.setCode_wsh(code);
        }
        if (request.getName_wsh() != null) {
            plan.setName_wsh(normalizeName(request.getName_wsh()));
        }
        if (request.getLevel_wsh() != null) {
            plan.setLevel_wsh(positiveInteger(request.getLevel_wsh(), "Plan level must be greater than zero"));
        }
        if (request.getPrice_wsh() != null) {
            plan.setPrice_wsh(money(request.getPrice_wsh(), "Plan price cannot be empty"));
        }
        if (request.getDuration_days_wsh() != null) {
            plan.setDuration_days_wsh(positiveInteger(request.getDuration_days_wsh(), "Plan duration must be greater than zero"));
        }
        if (request.getCoupon_count_wsh() != null) {
            plan.setCoupon_count_wsh(couponCount(request.getCoupon_count_wsh()));
        }
        if (request.getCoupon_template_id_wsh() != null) {
            couponService.requireMembershipTemplate(request.getCoupon_template_id_wsh());
            plan.setCoupon_template_id_wsh(request.getCoupon_template_id_wsh());
        }
        if (request.getStatus_wsh() != null) {
            plan.setStatus_wsh(normalizeStatus(request.getStatus_wsh()));
        }
        if (request.getSort_order_wsh() != null) {
            plan.setSort_order_wsh(request.getSort_order_wsh());
        }
        if (request.getRemark_wsh() != null) {
            plan.setRemark_wsh(trimToNull(request.getRemark_wsh()));
        }
        try {
            memberPlanMapper.updateById(plan);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, "Member plan code already exists");
        }
        return toDTO(plan);
    }

    @Transactional
    @Override
    public MemberPlanDTO updateStatus(Long id, Integer status) {
        MemberPlan plan = requirePlan(id);
        plan.setStatus_wsh(normalizeStatus(status));
        memberPlanMapper.updateById(plan);
        return toDTO(plan);
    }

    @Transactional
    @Override
    public void deletePlan(Long id) {
        requirePlan(id);
        // 有会员或订单引用时禁止删除
        Long membershipCount = userMembershipMapper.selectCount(
                new LambdaQueryWrapper<UserMembership>().eq(UserMembership::getPlan_id_wsh, id));
        if (membershipCount != null && membershipCount > 0) {
            throw new BusinessException(400, "Member plan has membership history; disable it instead");
        }
        Long orderCount = membershipOrderMapper.selectCount(
                new LambdaQueryWrapper<MembershipOrder>().eq(MembershipOrder::getPlan_id_wsh, id));
        if (orderCount != null && orderCount > 0) {
            throw new BusinessException(400, "Member plan has membership history; disable it instead");
        }
        memberPlanMapper.deleteById(id);
    }

    @Override
    public MemberPlanDTO toDTO(MemberPlan plan) {
        if (plan == null) {
            return null;
        }
        MemberPlanDTO dto = new MemberPlanDTO();
        BeanUtils.copyProperties(plan, dto);
        CouponTemplate template = couponService.getMembershipTemplate(plan.getCoupon_template_id_wsh());
        if (template != null) {
            dto.setCoupon_threshold_wsh(template.getThreshold_amount_wsh());
            dto.setCoupon_amount_wsh(template.getDiscount_amount_wsh());
        }
        return dto;
    }

    private MemberPlan requirePlan(Long id) {
        if (id == null) {
            throw new BusinessException(400, "Member plan id cannot be empty");
        }
        MemberPlan plan = memberPlanMapper.selectById(id);
        if (plan == null) {
            throw new BusinessException(404, "Member plan does not exist");
        }
        return plan;
    }

    private void ensureCodeAvailable(String code, Long excludeId) {
        Long count = memberPlanMapper.selectCount(new LambdaQueryWrapper<MemberPlan>()
                .eq(MemberPlan::getCode_wsh, code)
                .ne(excludeId != null, MemberPlan::getId_wsh, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(400, "Member plan code already exists");
        }
    }

    private String normalizeCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BusinessException(400, "Member plan code cannot be empty");
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (!PLAN_CODE_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException(400, "Member plan code must use 2-50 uppercase letters, numbers, or underscores");
        }
        return normalized;
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(400, "Member plan name cannot be empty");
        }
        String normalized = name.trim();
        if (normalized.length() > 100) {
            throw new BusinessException(400, "Member plan name cannot exceed 100 characters");
        }
        return normalized;
    }

    private Integer positiveInteger(Integer value, String message) {
        if (value == null || value <= 0) {
            throw new BusinessException(400, message);
        }
        return value;
    }

    private BigDecimal money(BigDecimal value, String nullMessage) {
        if (value == null) {
            throw new BusinessException(400, nullMessage);
        }
        BigDecimal money = value.setScale(2, RoundingMode.HALF_UP);
        if (money.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "Amount cannot be negative");
        }
        return money;
    }

    private int couponCount(Integer count) {
        if (count == null || count < 1 || count > 2) {
            throw new BusinessException(400, "每次开通或续费仅可赠送 1 至 2 张满减券");
        }
        return count;
    }

    private Integer normalizeStatus(Integer status) {
        if (status == null) {
            throw new BusinessException(400, "Member plan status cannot be empty");
        }
        if (status != STATUS_ENABLED && status != STATUS_DISABLED) {
            throw new BusinessException(400, "Unsupported member plan status");
        }
        return status;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
