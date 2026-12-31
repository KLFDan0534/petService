package com.pet.marketing.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.common.AfterCommit;
import com.pet.common.BusinessException;
import com.pet.marketing.dto.CouponDiscountResult;
import com.pet.marketing.dto.CouponGrantRequestDTO;
import com.pet.marketing.dto.CouponQuoteDTO;
import com.pet.marketing.dto.CouponQuoteRequestDTO;
import com.pet.marketing.dto.CouponTemplateCreateRequestDTO;
import com.pet.marketing.dto.CouponTemplateDTO;
import com.pet.marketing.dto.UserCouponDTO;
import com.pet.marketing.entity.CouponTemplate;
import com.pet.marketing.entity.CouponUsage;
import com.pet.marketing.entity.UserCoupon;
import com.pet.marketing.mapper.CouponTemplateMapper;
import com.pet.marketing.mapper.CouponUsageMapper;
import com.pet.marketing.mapper.UserCouponMapper;
import com.pet.marketing.service.CouponService;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {
    private static final int STATUS_ENABLED = 1;
    private static final int STATUS_DISABLED = 0;
    private static final String TYPE_AMOUNT = "amount";
    private static final String STATUS_AVAILABLE = "available";
    private static final String STATUS_LOCKED = "locked";
    private static final String STATUS_USED = "used";
    private static final String SOURCE_CLAIM = "claim";
    private static final String MEMBERSHIP = "membership";
    private static final String SOURCE_ADMIN = "admin";

    private final CouponTemplateMapper templateMapper;
    private final UserCouponMapper userCouponMapper;
    private final CouponUsageMapper usageMapper;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @Override
    public List<CouponTemplateDTO> listTemplates(boolean activeOnly) {
        LocalDateTime now = LocalDateTime.now();
        // activeOnly 同时控制状态与有效期三个条件
        List<CouponTemplate> templates = templateMapper.selectList(
                new LambdaQueryWrapper<CouponTemplate>()
                        .eq(CouponTemplate::getType_wsh, TYPE_AMOUNT)
                        .ne(activeOnly, CouponTemplate::getScope_type_wsh, MEMBERSHIP)
                        .eq(activeOnly, CouponTemplate::getStatus_wsh, STATUS_ENABLED)
                        .le(activeOnly, CouponTemplate::getValid_from_wsh, now)
                        .ge(activeOnly, CouponTemplate::getValid_to_wsh, now)
                        .orderByDesc(CouponTemplate::getCreated_at_wsh));
        return templates.stream().map(this::toTemplateDTO).collect(Collectors.toList());
    }

    @Transactional
    @Override
    public CouponTemplate createTemplate(Long adminId, CouponTemplateCreateRequestDTO request) {
        if (request == null) {
            throw new BusinessException(400, "优惠券请求不能为空");
        }
        String type = normalizeType(request.getType_wsh());
        validateTemplateRequest(request, type);

        CouponTemplate template = new CouponTemplate();
        template.setName_wsh(request.getName_wsh().trim());
        template.setType_wsh(type);
        template.setThreshold_amount_wsh(moneyOrZero(request.getThreshold_amount_wsh()));
        // 非当前类型的金额字段置 0 或 null，避免残留脏值
        template.setDiscount_amount_wsh(positiveMoney(request.getDiscount_amount_wsh()));
        template.setTotal_quantity_wsh(nonNegativeInteger(request.getTotal_quantity_wsh()));
        template.setIssued_quantity_wsh(0);
        template.setPer_user_limit_wsh(positiveIntegerOrDefault(request.getPer_user_limit_wsh(), 1));
        template.setValid_from_wsh(request.getValid_from_wsh());
        template.setValid_to_wsh(request.getValid_to_wsh());
        template.setStatus_wsh(request.getStatus_wsh() == null ? STATUS_ENABLED : normalizeStatus(request.getStatus_wsh()));
        template.setScope_type_wsh(normalizeScope(request.getScope_type_wsh()));
        // 平台券强制清空商家 ID
        template.setMerchant_id_wsh(template.getScope_type_wsh().equals("merchant") ? request.getMerchant_id_wsh() : null);
        template.setCreated_by_wsh(adminId);
        template.setRemark_wsh(request.getRemark_wsh());
        templateMapper.insert(template);
        return template;
    }

    @Transactional
    @Override
    public CouponTemplate updateTemplateStatus(Long templateId, Integer status) {
        CouponTemplate template = requireTemplate(templateId);
        template.setStatus_wsh(normalizeStatus(status));
        CouponTemplate update = new CouponTemplate();
        update.setId_wsh(templateId);
        update.setStatus_wsh(template.getStatus_wsh());
        templateMapper.updateById(update);
        return template;
    }

    @Transactional
    @Override
    public int grantToUser(Long adminId, Long templateId, CouponGrantRequestDTO request) {
        Long userId = request != null ? request.getUser_id_wsh() : null;
        if (userId == null) {
            throw new BusinessException(400, "用户ID不能为空");
        }
        if (userMapper.selectById(userId) == null) {
            throw new BusinessException(404, "用户不存在");
        }
        int quantity = requestQuantity(request);
        int issued = 0;
        // 逐张发放，超出限领的会被跳过
        for (int i = 0; i < quantity; i++) {
            if (issueOne(templateId, userId, SOURCE_ADMIN) != null) {
                issued++;
            }
        }
        if (issued > 0) {
            notifyCouponGranted(userId, templateId, issued);
        }
        return issued;
    }

    @Transactional
    @Override
    public int grantToAllUsers(Long adminId, Long templateId, CouponGrantRequestDTO request) {
        int quantity = requestQuantity(request);
        // 只发给状态正常的用户
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getStatus_wsh, 1));
        int issued = 0;
        for (User user : users) {
            int issuedToUser = 0;
            for (int i = 0; i < quantity; i++) {
                if (issueOne(templateId, user.getId_wsh(), SOURCE_ADMIN) != null) {
                    issuedToUser++;
                }
            }
            if (issuedToUser > 0) {
                issued += issuedToUser;
                notifyCouponGranted(user.getId_wsh(), templateId, issuedToUser);
            }
        }
        return issued;
    }

    @Transactional
    @Override
    public UserCoupon claim(Long userId, Long templateId) {
        // 限领超限或库存不足都按领取失败处理
        UserCoupon coupon = issueOne(templateId, userId, SOURCE_CLAIM);
        if (coupon == null) {
            throw new BusinessException(400, "优惠券领取次数已达上限");
        }
        return coupon;
    }

    @Override
    public List<UserCouponDTO> listMyCoupons(Long userId) {
        List<UserCoupon> coupons = userCouponMapper.selectList(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUser_id_wsh, userId)
                        .orderByDesc(UserCoupon::getCreated_at_wsh));
        return enrich(coupons);
    }

    @Override
    public List<UserCouponDTO> listAvailableCoupons(Long userId, Long merchantId, BigDecimal orderAmount) {
        LocalDateTime now = LocalDateTime.now();
        BigDecimal amount = moneyOrZero(orderAmount);
        // 依次过滤状态、有效期、模板可用、范围与门槛
        return listMyCoupons(userId).stream()
                .filter(c -> STATUS_AVAILABLE.equals(c.getStatus_wsh()))
                .filter(c -> c.getExpire_at_wsh() == null || !c.getExpire_at_wsh().isBefore(now))
                .filter(c -> c.getTemplate_id_wsh() != null && isTemplateAvailable(templateMapper.selectById(c.getTemplate_id_wsh()), now))
                .filter(c -> isScopeMatched(c.getScope_type_wsh(), c.getMerchant_id_wsh(), merchantId))
                .filter(c -> amount.compareTo(moneyOrZero(c.getThreshold_amount_wsh())) >= 0)
                .collect(Collectors.toList());
    }

    @Override
    public CouponQuoteDTO quote(Long userId, CouponQuoteRequestDTO request) {
        if (request == null) {
            throw new BusinessException(400, "报价请求不能为空");
        }
        CouponDiscountResult result = previewForOrder(
                userId,
                request.getUser_coupon_id_wsh(),
                request.getTotal_amount_wsh(),
                request.getMerchant_id_wsh(),
                request.getService_id_wsh());
        CouponQuoteDTO dto = new CouponQuoteDTO();
        dto.setUser_coupon_id_wsh(result.getUser_coupon_id_wsh());
        dto.setTemplate_id_wsh(result.getTemplate_id_wsh());
        dto.setCoupon_name_wsh(result.getCoupon_name_wsh());
        dto.setTotal_amount_wsh(moneyOrZero(request.getTotal_amount_wsh()));
        dto.setCoupon_discount_wsh(result.getCoupon_discount_wsh());
        dto.setFinal_amount_wsh(result.getFinal_amount_wsh());
        return dto;
    }

    @Override
    public CouponDiscountResult previewForOrder(Long userId,
                                                Long userCouponId,
                                                BigDecimal totalAmount,
                                                Long merchantId,
                                                Long serviceId) {
        BigDecimal orderAmount = moneyOrZero(totalAmount);
        CouponDiscountResult result = emptyResult(orderAmount);
        if (userCouponId == null) {
            return result;
        }

        UserCoupon userCoupon = requireUserCoupon(userCouponId, userId);
        CouponTemplate template = requireUsableTemplate(userCoupon.getTemplate_id_wsh());
        if (!STATUS_AVAILABLE.equals(userCoupon.getStatus_wsh())) {
            throw new BusinessException(400, "优惠券不可用");
        }
        if (userCoupon.getExpire_at_wsh() != null && userCoupon.getExpire_at_wsh().isBefore(LocalDateTime.now())) {
            throw new BusinessException(400, "优惠券已过期");
        }
        if (!isScopeMatched(template.getScope_type_wsh(), template.getMerchant_id_wsh(), merchantId)) {
            throw new BusinessException(400, "优惠券不能用于该商家");
        }
        if (orderAmount.compareTo(moneyOrZero(template.getThreshold_amount_wsh())) < 0) {
            throw new BusinessException(400, "订单金额未达到优惠券门槛");
        }

        BigDecimal couponDiscount = positiveMoney(template.getDiscount_amount_wsh()).min(orderAmount);
        BigDecimal finalAmount = orderAmount.subtract(couponDiscount);
        // 抵扣后金额兜底为 0，不出现负数
        result.setUser_coupon_id_wsh(userCoupon.getId_wsh());
        result.setTemplate_id_wsh(template.getId_wsh());
        result.setCoupon_name_wsh(template.getName_wsh());
        result.setCoupon_discount_wsh(couponDiscount);
        result.setFinal_amount_wsh(finalAmount.setScale(2, RoundingMode.HALF_UP));
        result.setSnapshot_wsh(toSnapshot(template, couponDiscount, result.getFinal_amount_wsh()));
        return result;
    }

    @Transactional
    @Override
    public void lockForOrder(Long userId, Long userCouponId, Long orderId, String orderNo, BigDecimal discountAmount) {
        if (userCouponId == null) {
            return;
        }
        BigDecimal discount = moneyOrZero(discountAmount);
        if (discount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(400, "优惠券抵扣金额必须大于 0");
        }
        // 原子更新锁定，避免并发重复占用同一张券 TODO 查看是否需要优化锁,不使用数据库锁,避免数据库性能问题和死锁
        int updated = userCouponMapper.lockForOrder(userCouponId, userId, orderId, orderNo, discount);
        if (updated == 0) {
            throw new BusinessException(400, "优惠券不可用，请重新选择");
        }
    }

    @Transactional
    @Override
    public void markUsedForOrder(Long orderId, String orderNo) {
        UserCoupon coupon = userCouponMapper.selectOne(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getOrder_id_wsh, orderId)
                        .eq(UserCoupon::getStatus_wsh, STATUS_LOCKED)
                        .last("LIMIT 1"));
        if (coupon == null) {
            return;
        }
        int updated = userCouponMapper.markUsedByOrderId(orderId);
        if (updated == 0) {
            throw new BusinessException(400, "优惠券状态已改变");
        }
        CouponUsage usage = new CouponUsage();
        usage.setUser_coupon_id_wsh(coupon.getId_wsh());
        usage.setTemplate_id_wsh(coupon.getTemplate_id_wsh());
        usage.setUser_id_wsh(coupon.getUser_id_wsh());
        usage.setOrder_id_wsh(orderId);
        usage.setOrder_no_wsh(orderNo);
        usage.setDiscount_amount_wsh(moneyOrZero(coupon.getDiscount_amount_wsh()));
        usage.setStatus_wsh(STATUS_USED);
        usageMapper.insert(usage);
    }

    @Transactional
    @Override
    public void releaseForOrder(Long orderId) {
        if (orderId == null) {
            return;
        }
        userCouponMapper.releaseByOrderId(orderId);
    }

    @Transactional
    @Override
    public void returnCoupon(Long couponIdWsh, Long userId, Long orderId) {

        if (couponIdWsh == null || userId == null || orderId == null) {
            return;
        }

        UserCoupon userCoupon = userCouponMapper.selectById(couponIdWsh);
        if (userCoupon == null || !userId.equals(userCoupon.getUser_id_wsh())) {
            throw new BusinessException(404, "优惠券不存在或不属于当前用户");
        }
        // 幂等：已不是 used（已返还或已过期）直接返回，避免退款消息重投时报错
        if (!STATUS_USED.equals(userCoupon.getStatus_wsh()) || !orderId.equals(userCoupon.getOrder_id_wsh())) {
            return;
        }
        // 原子返还：只有仍为 used 的券才会被更新，并发/重复消费只有一次生效
        if (userCouponMapper.returnToAvailable(couponIdWsh, userId, orderId) == 0) {
            return;
        }
        // 核销记录逻辑删除（实体带 @TableLogic），保留删除标记便于追溯
        usageMapper.delete(new LambdaQueryWrapper<CouponUsage>()
                .eq(CouponUsage::getUser_coupon_id_wsh, couponIdWsh)
                .eq(CouponUsage::getOrder_id_wsh, orderId));
    }

    @Override
    public CouponTemplate getMembershipTemplate(Long templateId) {
        CouponTemplate template = templateId == null ? null : templateMapper.selectById(templateId);
        if (!isTemplateAvailable(template, LocalDateTime.now()) || !MEMBERSHIP.equals(template.getScope_type_wsh())) {
            return null;
        }
        return template;
    }

    @Override
    public CouponTemplate requireMembershipTemplate(Long templateId) {
        CouponTemplate template = getMembershipTemplate(templateId);
        if (template == null) {
            throw new BusinessException(400, "套餐赠券不可用，请选择有效的会员满减券");
        }
        return template;
    }

    @Override
    @Transactional
    public void grantForMembership(Long userId, Long templateId, int count) {
        if (userId == null || count < 1 || count > 2) {
            throw new BusinessException(400, "会员赠券参数有误");
        }
        CouponTemplate template = requireMembershipTemplate(templateId);
        if (templateMapper.increaseIssuedQuantity(templateId, count) != 1) {
            throw new BusinessException(400, "会员赠券库存不足");
        }
        // 限领按每笔会员订单计算，续费不受历史赠券数量影响。
        LocalDateTime expiry = LocalDateTime.now().plusDays(30);
        if (template.getValid_to_wsh() != null && template.getValid_to_wsh().isBefore(expiry)) {
            expiry = template.getValid_to_wsh();
        }
        for (int i = 0; i < count; i++) {
            insertCoupon(templateId, userId, MEMBERSHIP, expiry);
        }
        notifyCouponGranted(userId, templateId, count);
    }

    /** 发券到账通知；通知失败不影响发券结果。 */
    private void notifyCouponGranted(Long userId, Long templateId, int count) {
        if (userId == null || count <= 0) {
            return;
        }
        AfterCommit.run(() -> {
            try {
                CouponTemplate template = templateId == null ? null : templateMapper.selectById(templateId);
                String name = template != null && template.getName_wsh() != null && !template.getName_wsh().isBlank()
                        ? "「" + template.getName_wsh() + "」" : "";
                Notification notification = new Notification();
                notification.setUser_id_wsh(userId);
                notification.setTitle_wsh("优惠券到账");
                notification.setContent_wsh("您已收到 " + count + " 张优惠券" + name
                        + "，请前往我的优惠券查看有效期。");
                notification.setType_wsh("coupon");
                notification.setRelated_id_wsh(templateId != null ? templateId : userId);
                notification.setIs_read_wsh(0);
                notificationService.create(notification);
            } catch (Exception e) {
                log.warn("优惠券到账通知发送失败: userId={}, templateId={}", userId, templateId, e);
            }
        });
    }

    private UserCoupon issueOne(Long templateId, Long userId, String source) {
        // 同模板领券串行检查限额，避免并发请求同时通过限领校验。
        CouponTemplate template = templateMapper.selectOne(new LambdaQueryWrapper<CouponTemplate>()
                .eq(CouponTemplate::getId_wsh, templateId).last("FOR UPDATE"));
        validateUsableTemplate(template);
        if (MEMBERSHIP.equals(template.getScope_type_wsh())) {
            throw new BusinessException(400, "会员赠券仅限开通或续费时发放");
        }
        List<UserCoupon> owned = userCouponMapper.selectList(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getTemplate_id_wsh, templateId)
                        .eq(UserCoupon::getUser_id_wsh, userId).last("FOR UPDATE"));
        int limit = template.getPer_user_limit_wsh() == null ? 1 : template.getPer_user_limit_wsh();
        // 已达每人限领上限，不再发放
        if (owned.size() >= limit) {
            return null;
        }
        // 原子累加库存，失败即视为库存不足
        if (templateMapper.increaseIssuedQuantity(templateId, 1) == 0) {
            throw new BusinessException(400, "优惠券库存不足");
        }
        return insertCoupon(templateId, userId, source, template.getValid_to_wsh());
    }

    private UserCoupon insertCoupon(Long templateId, Long userId, String source, LocalDateTime expiresAt) {
        UserCoupon coupon = new UserCoupon();
        coupon.setTemplate_id_wsh(templateId);
        coupon.setUser_id_wsh(userId);
        coupon.setStatus_wsh(STATUS_AVAILABLE);
        coupon.setSource_wsh(source);
        coupon.setExpire_at_wsh(expiresAt);
        if (userCouponMapper.insert(coupon) != 1) {
            throw new BusinessException(500, "发券失败");
        }
        return coupon;
    }

    private List<UserCouponDTO> enrich(List<UserCoupon> coupons) {
        if (coupons == null || coupons.isEmpty()) {
            return List.of();
        }
        // 批量查模板，避免逐条查询
        Set<Long> templateIds = coupons.stream()
                .map(UserCoupon::getTemplate_id_wsh)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, CouponTemplate> templateMap = templateIds.isEmpty()
                ? Map.of()
                : templateMapper.selectBatchIds(templateIds).stream()
                .collect(Collectors.toMap(CouponTemplate::getId_wsh, Function.identity(), (a, b) -> a));
        return coupons.stream().map(c -> toUserCouponDTO(c, templateMap.get(c.getTemplate_id_wsh()))).collect(Collectors.toList());
    }

    private CouponTemplate requireTemplate(Long templateId) {
        if (templateId == null) {
            throw new BusinessException(400, "优惠券模板ID为空");
        }
        CouponTemplate template = templateMapper.selectById(templateId);
        if (template == null) {
            throw new BusinessException(404, "该优惠券模板不存在");
        }
        return template;
    }

    private CouponTemplate requireUsableTemplate(Long templateId) {
        CouponTemplate template = requireTemplate(templateId);
        validateUsableTemplate(template);
        return template;
    }

    private void validateUsableTemplate(CouponTemplate template) {
        if (template == null) {
            throw new BusinessException(404, "优惠券模板不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!TYPE_AMOUNT.equals(template.getType_wsh())) {
            throw new BusinessException(400, "仅支持满减券");
        }
        if (template.getStatus_wsh() == null || template.getStatus_wsh() != STATUS_ENABLED) {
            throw new BusinessException(400, "优惠券模板已禁用");
        }
        if (template.getValid_from_wsh() != null && template.getValid_from_wsh().isAfter(now)) {
            throw new BusinessException(400, "优惠券模板未生效");
        }
        if (template.getValid_to_wsh() != null && template.getValid_to_wsh().isBefore(now)) {
            throw new BusinessException(400, "优惠券模板已过期");
        }
    }

    private boolean isTemplateAvailable(CouponTemplate template, LocalDateTime now) {
        if (template == null || !TYPE_AMOUNT.equals(template.getType_wsh()) || template.getStatus_wsh() == null || template.getStatus_wsh() != STATUS_ENABLED) {
            return false;
        }
        if (template.getValid_from_wsh() != null && template.getValid_from_wsh().isAfter(now)) {
            return false;
        }
        return template.getValid_to_wsh() == null || !template.getValid_to_wsh().isBefore(now);
    }

    private UserCoupon requireUserCoupon(Long userCouponId, Long userId) {
        if (userCouponId == null) {
            throw new BusinessException(400, "用户券ID不能为空");
        }
        UserCoupon coupon = userCouponMapper.selectById(userCouponId);
        if (coupon == null || !Objects.equals(coupon.getUser_id_wsh(), userId)) {
            throw new BusinessException(404, "用户券不存在");
        }
        return coupon;
    }

    private CouponDiscountResult emptyResult(BigDecimal orderAmount) {
        CouponDiscountResult result = new CouponDiscountResult();
        result.setCoupon_discount_wsh(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        result.setFinal_amount_wsh(orderAmount.setScale(2, RoundingMode.HALF_UP));
        result.setSnapshot_wsh("{}");
        return result;
    }

    private String toSnapshot(CouponTemplate template,
                              BigDecimal couponDiscount,
                              BigDecimal finalAmount) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("template_id_wsh", template.getId_wsh());
        data.put("name_wsh", template.getName_wsh());
        data.put("type_wsh", template.getType_wsh());
        data.put("coupon_discount_wsh", couponDiscount);
        data.put("final_amount_wsh", finalAmount);
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return "{}";
        }
    }

    private boolean isScopeMatched(String scopeType, Long scopeMerchantId, Long merchantId) {
        String scope = normalizeScope(scopeType);
        // 平台券对所有商家通用
        if ("platform".equals(scope) || MEMBERSHIP.equals(scope)) {
            return true;
        }
        return merchantId != null && Objects.equals(scopeMerchantId, merchantId);
    }

    private void validateTemplateRequest(CouponTemplateCreateRequestDTO request, String type) {
        if (request.getValid_from_wsh() == null || request.getValid_to_wsh() == null) {
            throw new BusinessException(400, "优惠券有效期不能为空");
        }
        if (!request.getValid_to_wsh().isAfter(request.getValid_from_wsh())) {
            throw new BusinessException(400, "优惠券有效期结束时间必须晚于有效期开始时间 ");
        }
        if (!TYPE_AMOUNT.equals(type)) {
            throw new BusinessException(400, "仅支持满减券");
        }
        BigDecimal threshold = positiveMoney(request.getThreshold_amount_wsh());
        if (positiveMoney(request.getDiscount_amount_wsh()).compareTo(threshold) > 0) {
            throw new BusinessException(400, "减免金额不能大于使用门槛");
        }
        String scope = normalizeScope(request.getScope_type_wsh());
        if ("merchant".equals(scope) && request.getMerchant_id_wsh() == null) {
            throw new BusinessException(400, "商户券需要商户ID");
        }
    }

    private CouponTemplateDTO toTemplateDTO(CouponTemplate template) {
        CouponTemplateDTO dto = new CouponTemplateDTO();
        BeanUtils.copyProperties(template, dto);
        return dto;
    }

    private UserCouponDTO toUserCouponDTO(UserCoupon coupon, CouponTemplate template) {
        UserCouponDTO dto = new UserCouponDTO();
        BeanUtils.copyProperties(coupon, dto);
        if (STATUS_AVAILABLE.equals(coupon.getStatus_wsh()) && coupon.getExpire_at_wsh() != null
                && coupon.getExpire_at_wsh().isBefore(LocalDateTime.now())) {
            dto.setStatus_wsh("expired");
        }
        // 模板缺失时只返回券自身字段
        if (template != null) {
            dto.setName_wsh(template.getName_wsh());
            dto.setType_wsh(template.getType_wsh());
            dto.setThreshold_amount_wsh(template.getThreshold_amount_wsh());
            dto.setDiscount_amount_template_wsh(template.getDiscount_amount_wsh());
            dto.setScope_type_wsh(template.getScope_type_wsh());
            dto.setMerchant_id_wsh(template.getMerchant_id_wsh());
        }
        return dto;
    }

    private String normalizeType(String type) {
        return type == null ? "" : type.trim().toLowerCase();
    }

    private String normalizeScope(String scope) {
        String value = scope == null || scope.isBlank() ? "platform" : scope.trim().toLowerCase();
        if (!List.of("platform", "merchant", MEMBERSHIP).contains(value)) {
            throw new BusinessException(400, "不支持的优惠券范围");
        }
        return value;
    }

    private Integer normalizeStatus(Integer status) {
        int value = status == null ? STATUS_ENABLED : status;
        if (value != STATUS_ENABLED && value != STATUS_DISABLED) {
            throw new BusinessException(400, "不支持的优惠券状态");
        }
        return value;
    }

    private Integer nonNegativeInteger(Integer value) {
        if (value == null) {
            return null;
        }
        if (value < 0) {
            throw new BusinessException(400, "数量不能为负");
        }
        return value;
    }

    private Integer positiveIntegerOrDefault(Integer value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value <= 0) {
            throw new BusinessException(400, "限制必须大于零");
        }
        return value;
    }

    private int requestQuantity(CouponGrantRequestDTO request) {
        return positiveIntegerOrDefault(request != null ? request.getQuantity_wsh() : null, 1);
    }

    private BigDecimal positiveMoney(BigDecimal value) {
        BigDecimal money = moneyOrNull(value);
        if (money == null || money.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(400, "金额必须大于零");
        }
        return money;
    }

    private BigDecimal moneyOrZero(BigDecimal value) {
        BigDecimal money = moneyOrNull(value);
        return money == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : money;
    }

    private BigDecimal moneyOrNull(BigDecimal value) {
        if (value == null) {
            return null;
        }
        BigDecimal money = value.setScale(2, RoundingMode.HALF_UP);
        // 负数金额统一在这里被拒绝
        if (money.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "金额不能为负");
        }
        return money;
    }
}
