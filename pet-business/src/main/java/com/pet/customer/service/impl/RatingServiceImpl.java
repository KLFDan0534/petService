package com.pet.customer.service.impl;

import lombok.extern.slf4j.Slf4j;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pet.common.BookingErrorCode;
import com.pet.common.BusinessException;
import com.pet.common.OrderStatus;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.customer.dto.RatingCreateRequestDTO;
import com.pet.customer.dto.RatingDTO;
import com.pet.customer.entity.Rating;
import com.pet.customer.mapper.RatingMapper;
import com.pet.customer.service.RatingService;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.ServiceItemMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 【业务模块】评价管理（实现）
 * 业务作用：提供用户对服务和照护者的评价及回复逻辑，商家评分由旗下服务评价汇总。
 * 支持两种评价目标类型：service（服务）、keeper（照护者）。
 */
@Service
@Slf4j
public class RatingServiceImpl implements RatingService {

    private static final String TARGET_SERVICE = "service";
    private static final String TARGET_KEEPER = "keeper";
    private static final String TARGET_MERCHANT = "merchant";
    private static final BigDecimal DEFAULT_RATING = new BigDecimal("5.00");

    private final RatingMapper ratingMapper;
    private final OrderMapper orderMapper;
    private final MerchantMapper merchantMapper;
    private final KeeperMapper keeperMapper;
    private final ServiceItemMapper serviceItemMapper;

    public RatingServiceImpl(RatingMapper ratingMapper,
                             OrderMapper orderMapper,
                             MerchantMapper merchantMapper,
                             KeeperMapper keeperMapper,
                             ServiceItemMapper serviceItemMapper) {
        this.ratingMapper = ratingMapper;
        this.orderMapper = orderMapper;
        this.merchantMapper = merchantMapper;
        this.keeperMapper = keeperMapper;
        this.serviceItemMapper = serviceItemMapper;
    }

    /**
     * 按目标查询评价列表。
     * merchant 作为只读汇总入口，返回该商家旗下所有服务的评价；历史商家评价不再展示。
     */
    @Override
    public List<RatingDTO> getRatingsByTarget(Long targetId, String targetType) {
        log.info("调用 getRatingsByTarget()");
        if (targetId == null || targetType == null || targetType.isBlank()) {
            return List.of();
        }
        String type = targetType.trim().toLowerCase(Locale.ROOT);
        if (TARGET_MERCHANT.equals(type)) {
            List<ServiceItem> services = serviceItemMapper.selectList(
                    new LambdaQueryWrapper<ServiceItem>()
                            .select(ServiceItem::getId_wsh)
                            .eq(ServiceItem::getMerchant_id_wsh, targetId));
            if (services == null || services.isEmpty()) {
                return List.of();
            }
            List<Long> serviceIds = services.stream()
                    .map(ServiceItem::getId_wsh)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            if (serviceIds.isEmpty()) {
                return List.of();
            }
            return toDTOList(ratingMapper.selectList(
                    new LambdaQueryWrapper<Rating>()
                            .eq(Rating::getTarget_type_wsh, TARGET_SERVICE)
                            .in(Rating::getTarget_id_wsh, serviceIds)
                            .orderByDesc(Rating::getCreated_at_wsh)));
        }
        if (!TARGET_SERVICE.equals(type) && !TARGET_KEEPER.equals(type)) {
            return List.of();
        }
        return toDTOList(ratingMapper.selectList(
                new LambdaQueryWrapper<Rating>()
                        .eq(Rating::getTarget_id_wsh, targetId)
                        .eq(Rating::getTarget_type_wsh, type)
                        .orderByDesc(Rating::getCreated_at_wsh)));
    }

    /**
     * 业务作用：返回当前用户提交的服务/照护者评价列表。
     * 业务规则：orderId 为空时返回本人全部评价，仅限当前用户本人。
     */
    @Override
    public List<RatingDTO> getMyRatingsByOrder(Long userId, Long orderId) {
        log.info("调用 getMyRatingsByOrder()");
        LambdaQueryWrapper<Rating> query = new LambdaQueryWrapper<Rating>()
                .eq(Rating::getUser_id_wsh, userId)
                .in(Rating::getTarget_type_wsh, List.of(TARGET_SERVICE, TARGET_KEEPER));
        if (orderId != null) {
            query.eq(Rating::getOrder_id_wsh, orderId);
        }
        query.orderByDesc(Rating::getCreated_at_wsh);
        return toDTOList(ratingMapper.selectList(query));
    }
    /**
     * 创建评价。
     * service/keeper 可评价；merchant 已取消。创建后刷新照护者评分，服务评价同时刷新所属商家评分。
     */
    @Transactional
    @Override
    @CacheEvict(cacheNames = {"service-item-page"}, allEntries = true)
    public RatingDTO createRating(Long userId, RatingCreateRequestDTO request) {
        log.info("调用 createRating()");
        if (request == null) {
            throw new BusinessException(400, "评价信息不能为空");
        }
        String targetType = normalizeTargetType(request.getTarget_type_wsh());
        if (request.getTarget_id_wsh() == null) {
            throw new BusinessException(400, "评价目标不能为空");
        }
        if (request.getScore_wsh() == null || request.getScore_wsh() < 1 || request.getScore_wsh() > 5) {
            throw new BusinessException(400, "评分必须在 1-5 之间");
        }

        PetOrder order;
        if (TARGET_SERVICE.equals(targetType) && request.getOrder_id_wsh() == null) {
            List<PetOrder> completedOrders = orderMapper.selectList(new LambdaQueryWrapper<PetOrder>()
                    .eq(PetOrder::getService_id_wsh, request.getTarget_id_wsh())
                    .eq(PetOrder::getOwner_id_wsh, userId)
                    .eq(PetOrder::getStatus_wsh, OrderStatus.COMPLETED)
                    .orderByDesc(PetOrder::getCreated_at_wsh)
                    .last("LIMIT 1"));
            order = completedOrders == null || completedOrders.isEmpty() ? null : completedOrders.get(0);
            if (order == null) {
                throw new BusinessException(400, BookingErrorCode.ORDER_NOT_COMPLETED, "订单未完成，无法评价");
            }
        } else {
            if (request.getOrder_id_wsh() == null) {
                throw new BusinessException(400, "订单不能为空");
            }
            order = orderMapper.selectById(request.getOrder_id_wsh());
            if (order == null) {
                throw new BusinessException(404, "订单不存在");
            }
        }

        // 仅已完成订单可评价
        if (!OrderStatus.COMPLETED.equals(order.getStatus_wsh())) {
            throw new BusinessException(400, BookingErrorCode.ORDER_NOT_COMPLETED, "订单未完成，无法评价");
        }
        if (!Objects.equals(userId, order.getOwner_id_wsh())) {
            throw new BusinessException(400, BookingErrorCode.RATING_TARGET_MISMATCH,
                    "订单不属于当前用户，禁止评价他人订单");
        }
        assertTargetBelongsOrder(request.getTarget_id_wsh(), targetType, order);

        // 同一订单同一维度只能评一次
        Long count = ratingMapper.selectCount(
                new LambdaQueryWrapper<Rating>()
                        .eq(Rating::getOrder_id_wsh, order.getId_wsh())
                        .eq(Rating::getUser_id_wsh, userId)
                        .eq(Rating::getTarget_type_wsh, targetType));
        if (count != null && count > 0) {
            throw new BusinessException(400, BookingErrorCode.RATING_ALREADY_EXISTS, "已评价过该订单的该维度");
        }

        Rating rating = new Rating();
        rating.setOrder_id_wsh(order.getId_wsh());
        rating.setUser_id_wsh(userId);
        rating.setTarget_id_wsh(request.getTarget_id_wsh());
        rating.setTarget_type_wsh(targetType);
        rating.setScore_wsh(request.getScore_wsh());
        rating.setContent_wsh(request.getContent_wsh());
        rating.setImages_wsh(request.getImages_wsh());
        try {
            ratingMapper.insert(rating);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, BookingErrorCode.RATING_ALREADY_EXISTS,
                    "已评价过该订单的该维度");
        }
        refreshTargetScore(rating.getTarget_id_wsh(), targetType);
        return toDTO(rating);
    }

    private String normalizeTargetType(String targetType) {
        if (targetType == null || targetType.isBlank()) {
            throw new BusinessException(400, "评价目标不能为空");
        }
        String normalized = targetType.trim().toLowerCase(Locale.ROOT);
        if (TARGET_MERCHANT.equals(normalized)) {
            throw new BusinessException(400, "商家评价已取消，请评价具体服务");
        }
        if (!TARGET_SERVICE.equals(normalized) && !TARGET_KEEPER.equals(normalized)) {
            throw new BusinessException(400, "不支持的评价目标类型");
        }
        return normalized;
    }

    /**
     * 校验评价目标与订单的实际归属一致（防止对订单无关对象刷评）。
     */
    private void assertTargetBelongsOrder(Long targetId, String targetType, PetOrder order) {
        boolean matched = switch (targetType) {
            case TARGET_KEEPER -> order.getKeeper_id_wsh() != null
                    && Objects.equals(order.getKeeper_id_wsh(), targetId);
            case TARGET_SERVICE -> Objects.equals(order.getService_id_wsh(), targetId);
            default -> throw new BusinessException(400, "不支持的评价目标类型");
        };
        if (!matched) {
            throw new BusinessException(400, BookingErrorCode.RATING_TARGET_MISMATCH, "评价目标与订单不一致");
        }
    }

    /**
     * 刷新被评价对象的评分：照护者按本人评价聚合，商家按旗下服务评价聚合。
     */
    private void refreshTargetScore(Long targetId, String targetType) {
        if (TARGET_KEEPER.equals(targetType)) {
            List<Map<String, Object>> rows = ratingMapper.aggregateByTargets(TARGET_KEEPER, Set.of(targetId));
            BigDecimal avg = averageScore(rows);
            Keeper keeper = new Keeper();
            keeper.setId_wsh(targetId);
            keeper.setRating_wsh(avg);
            keeperMapper.updateById(keeper);
        } else if (TARGET_SERVICE.equals(targetType)) {
            ServiceItem service = serviceItemMapper.selectById(targetId);
            if (service == null || service.getMerchant_id_wsh() == null) {
                return;
            }
            List<Map<String, Object>> rows = ratingMapper.aggregateMerchantByServices(
                    Set.of(service.getMerchant_id_wsh()));
            BigDecimal avg = averageScore(rows);
            Merchant merchant = new Merchant();
            merchant.setId_wsh(service.getMerchant_id_wsh());
            merchant.setRating_wsh(avg);
            merchantMapper.updateById(merchant);
        }
    }

    private BigDecimal averageScore(List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return DEFAULT_RATING;
        }
        Object value = rows.get(0).get("avgScore");
        if (value == null) {
            return DEFAULT_RATING;
        }
        return BigDecimal.valueOf(((Number) value).doubleValue()).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 回复评价。
     * 商家可回复自己旗下服务的评价，照护者可回复自己的评价；历史商家评价不再允许回复。
     */
    @Transactional
    @Override
    public RatingDTO replyRating(Long id, String reply, Long userId) {
        log.info("调用 replyRating()");
        Rating rating = ratingMapper.selectById(id);
        if (rating == null) {
            throw new BusinessException(404, "评价记录不存在");
        }
        String type = rating.getTarget_type_wsh() == null
                ? "" : rating.getTarget_type_wsh().trim().toLowerCase(Locale.ROOT);
        if (TARGET_MERCHANT.equals(type)) {
            throw new BusinessException(400, "历史商家评价不支持回复");
        } else if (TARGET_KEEPER.equals(type)) {
            Keeper keeper = keeperMapper.selectOne(
                    new LambdaQueryWrapper<Keeper>().eq(Keeper::getUser_id_wsh, userId));
            if (keeper == null || !Objects.equals(keeper.getId_wsh(), rating.getTarget_id_wsh())) {
                throw new BusinessException(403, "无权回复该评价");
            }
        } else if (TARGET_SERVICE.equals(type)) {
            Merchant merchant = merchantMapper.selectOne(
                    new LambdaQueryWrapper<Merchant>().eq(Merchant::getUser_id_wsh, userId));
            ServiceItem service = serviceItemMapper.selectById(rating.getTarget_id_wsh());
            if (merchant == null || service == null
                    || !Objects.equals(merchant.getId_wsh(), service.getMerchant_id_wsh())) {
                throw new BusinessException(403, "无权回复该评价");
            }
        } else {
            throw new BusinessException(400, "不支持的评价目标类型");
        }
        rating.setReply_wsh(reply);
        rating.setReply_at_wsh(LocalDateTime.now());
        ratingMapper.updateById(rating);
        return toDTO(rating);
    }

    private RatingDTO toDTO(Rating rating) {
        if (rating == null) return null;
        RatingDTO dto = new RatingDTO();
        dto.setId_wsh(rating.getId_wsh());
        dto.setOrder_id_wsh(rating.getOrder_id_wsh());
        dto.setUser_id_wsh(rating.getUser_id_wsh());
        dto.setTarget_id_wsh(rating.getTarget_id_wsh());
        dto.setTarget_type_wsh(rating.getTarget_type_wsh());
        dto.setScore_wsh(rating.getScore_wsh());
        dto.setContent_wsh(rating.getContent_wsh());
        dto.setImages_wsh(rating.getImages_wsh());
        dto.setReply_wsh(rating.getReply_wsh());
        dto.setReply_at_wsh(rating.getReply_at_wsh());
        dto.setCreated_at_wsh(rating.getCreated_at_wsh());
        return dto;
    }

    private List<RatingDTO> toDTOList(List<Rating> list) {
        if (list == null) return List.of();
        return list.stream().map(this::toDTO).collect(Collectors.toList());
    }
}