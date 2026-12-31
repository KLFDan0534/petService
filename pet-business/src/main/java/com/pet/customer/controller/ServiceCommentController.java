package com.pet.customer.controller;

import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.OrderStatus;
import com.pet.common.Result;
import com.pet.customer.dto.ServiceCommentCreateRequestDTO;
import com.pet.customer.dto.ServiceCommentDTO;
import com.pet.customer.mapper.RatingMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 服务评论接口：服务详情页展示（公开只读）与宠物主提交评价（登录）。
 * 评价只针对服务；商家评分由旗下服务评价汇总计算（见 MerchantServiceImpl.toDTO）。
 */
@RestController
@RequestMapping("/api/services")
@Tag(name = "【用户端】服务评论", description = "服务详情页评论展示与提交评价")
@Slf4j
public class ServiceCommentController {

    private final RatingMapper ratingMapper;
    private final OrderMapper orderMapper;
    private final MerchantMapper merchantMapper;
    private final NotificationService notificationService;

    public ServiceCommentController(RatingMapper ratingMapper, OrderMapper orderMapper,
                                    MerchantMapper merchantMapper, NotificationService notificationService) {
        this.ratingMapper = ratingMapper;
        this.orderMapper = orderMapper;
        this.merchantMapper = merchantMapper;
        this.notificationService = notificationService;
    }

    @GetMapping("/{serviceId}/comments")
    @Operation(summary = "服务评论列表", description = "按时间倒序返回该服务的评论（只读）")
    public Result<List<ServiceCommentDTO>> list(@PathVariable Long serviceId) {
        if (serviceId == null) {
            return Result.success(List.of());
        }
        return Result.success(ratingMapper.selectServiceComments(serviceId));
    }

    /**
     * 当前用户自己提交过的全部服务评价（含评分、内容、服务名、商家回复），按时间倒序。
     */
    @GetMapping("/comments/mine")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "我的评价", description = "当前用户提交过的全部服务评价")
    public Result<List<ServiceCommentDTO>> myComments(@AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(ratingMapper.selectMyServiceComments(token.getUserId()));
    }

    /**
     * 当前用户是否已对该订单评价：订单详情页据此隐藏「评价服务」按钮。
     */
    @GetMapping("/{serviceId}/comments/rated")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "是否已评价", description = "当前用户对该订单是否已提交服务评价")
    public Result<Boolean> rated(@PathVariable Long serviceId,
                                 @RequestParam Long orderId,
                                 @AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(ratingMapper.countOrderRating(orderId, token.getUserId(), serviceId) > 0);
    }

    /**
     * 提交服务评价：仅订单主人、仅已完成订单、仅该订单对应的服务，每单一次。
     */
    @PostMapping("/{serviceId}/comments")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "评价服务", description = "订单完成后对服务评分，每单一次")
    public Result<Void> create(@PathVariable Long serviceId,
                               @RequestBody ServiceCommentCreateRequestDTO body,
                               @AuthenticationPrincipal JwtAuthenticationToken token) {
        PetOrder order = body.getOrder_id_wsh() == null ? null : orderMapper.selectById(body.getOrder_id_wsh());
        if (order == null || !token.getUserId().equals(order.getOwner_id_wsh())) {
            return Result.error(404, "订单不存在");
        }
        if (!OrderStatus.COMPLETED.equals(order.getStatus_wsh())) {
            return Result.error(400, "订单完成后才能评价");
        }
        if (!serviceId.equals(order.getService_id_wsh())) {
            return Result.error(400, "订单与服务不匹配");
        }
        Integer score = body.getScore_wsh();
        if (score == null || score < 1 || score > 5) {
            return Result.error(400, "评分须为 1-5 分");
        }
        try {
            ratingMapper.insertServiceRating(body.getOrder_id_wsh(), token.getUserId(), serviceId, score, body.getContent_wsh());
        } catch (DuplicateKeyException e) {
            return Result.error(400, "该订单已评价过");
        }
        notifyMerchant(order, token.getUserId(), score, body.getContent_wsh());
        return Result.success();
    }

    /** 评价成功后通知订单所属商家；通知失败不影响评价提交。 */
    private void notifyMerchant(PetOrder order, Long reviewerUserId, Integer score, String content) {
        if (order.getMerchant_id_wsh() == null) {
            return;
        }
        try {
            Merchant merchant = merchantMapper.selectById(order.getMerchant_id_wsh());
            if (merchant == null || merchant.getUser_id_wsh() == null) {
                return;
            }
            Notification notification = new Notification();
            notification.setUser_id_wsh(merchant.getUser_id_wsh());
            notification.setSender_id_wsh(reviewerUserId);
            notification.setTitle_wsh("收到新的服务评价");
            notification.setContent_wsh("订单「" + order.getOrder_no_wsh() + "」收到新的服务评价：评分 "
                    + score + " 分"
                    + (content != null && !content.isBlank() ? "，评价内容：" + content.trim() : "")
                    + "。");
            notification.setType_wsh("service_comment");
            notification.setRelated_id_wsh(order.getId_wsh());
            notification.setIs_read_wsh(0);
            notificationService.create(notification);
        } catch (Exception e) {
            log.warn("服务评价通知商家失败: orderId={}, merchantId={}",
                    order.getId_wsh(), order.getMerchant_id_wsh(), e);
        }
    }
}
