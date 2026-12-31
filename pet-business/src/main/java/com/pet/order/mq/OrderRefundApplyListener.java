package com.pet.order.mq;

import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.RefundStatus;
import com.pet.config.RabbitMQConfig;
import com.pet.customer.mapper.MqConsumeLogMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.operation.service.RoleRecipientResolver;
import com.pet.order.entity.PetOrder;
import com.pet.order.entity.Refund;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.mapper.RefundMapper;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 【消费者】order.refund.apply 队列
 *
 * 业务作用：消费用户发起退款申请事件，给订单所属商家创建站内通知并推送 SSE，
 * 同时为待审核的退款申请通知全部平台管理员；通知内容说明「谁、哪笔订单、金额、原因」。
 * 待审核的退款提醒商家前往退款处理页提交申诉理由，提醒管理员前往退款管理审核；
 * 未送达门店已自动退款的则告知商家结果，不再打扰管理员。
 *
 * 调用链：
 * RefundServiceImpl.createRefund()
 *   ↓ 事务提交后
 * MessageSender.sendOrderRefundApply(refundId)
 *   ↓
 * 本类 handleOrderRefundApply(refundId)
 *
 * 异常处理：处理失败 nack 且不重新入队，由 DLX 转入 order.refund.apply.dead。
 * 注意事项：消息只携带退款单 ID，订单/商家/用户信息以数据库当前值为准；通过消费台账保证同一退款单同一接收人只通知一次。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderRefundApplyListener {

    /** 消费台账里的消费者标识，与队列语义对齐 */
    private static final String CONSUMER = "order-refund-apply";

    private final RefundMapper refundMapper;
    private final OrderMapper orderMapper;
    private final MerchantMapper merchantMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;
    private final MqConsumeLogMapper consumeLogMapper;
    private final RoleRecipientResolver roleRecipientResolver;

    /**
     * 消费用户退款申请事件（MQ 入口）。
     *
     * @param refundIdStr 退款单 ID（消息体，字符串形式）
     * @param message AMQP 消息
     * @param channel RabbitMQ 信道
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_REFUND_APPLY)
    public void handleOrderRefundApply(String refundIdStr, Message message, Channel channel) {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            log.info("用户退款申请通知: {}", refundIdStr);
            process(refundIdStr);
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理用户退款申请通知失败，将转入死信队列: {}", refundIdStr, e);
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (Exception nackError) {
                log.error("用户退款申请通知 nack 失败: {}", refundIdStr, nackError);
            }
        }
    }

    /**
     * 按退款单查询订单，分别通知管理员（仅待审核）与订单所属商家。
     *
     * 退款单或订单不存在时静默跳过；通知创建失败时释放幂等占位并抛出，
     * 由监听器 nack 转入死信队列，避免消息被确认后通知永久丢失。
     */
    private void process(String refundIdStr) {
        if (refundIdStr == null || refundIdStr.isBlank()) {
            log.warn("收到空的退款申请通知消息载荷");
            return;
        }
        Long refundId;
        try {
            refundId = Long.valueOf(refundIdStr.trim());
        } catch (NumberFormatException e) {
            log.warn("退款申请通知载荷不是合法退款 ID: {}", refundIdStr);
            return;
        }

        Refund refund = refundMapper.selectById(refundId);
        if (refund == null) {
            log.warn("退款单不存在，退款申请通知跳过: refundId={}", refundId);
            return;
        }
        PetOrder order = orderMapper.selectById(refund.getOrder_id_wsh());
        if (order == null) {
            log.warn("订单不存在，退款申请通知跳过: refundId={}, orderId={}", refundId, refund.getOrder_id_wsh());
            return;
        }
        boolean pendingAudit = RefundStatus.PENDING.equals(refund.getStatus_wsh());
        if (pendingAudit) {
            notifyAdmins(refund, order);
        }
        notifyMerchant(refund, order, pendingAudit);
    }

    /**
     * 给所有有效管理员发送待审核退款提醒。
     */
    private void notifyAdmins(Refund refund, PetOrder order) {
        List<Long> adminUserIds = roleRecipientResolver.findActiveUserIdsByRole("ADMIN");
        if (adminUserIds.isEmpty()) {
            log.warn("未找到可通知的管理员，退款申请管理员通知跳过: refundId={}", refund.getId_wsh());
            return;
        }
        String ownerName = resolveOwnerName(order.getOwner_id_wsh());
        String amountText = amountText(refund);
        String orderNoText = orderNoText(refund, order);
        String reasonText = reasonText(refund);
        for (Long adminUserId : adminUserIds) {
            String eventKey = refund.getId_wsh() + ":admin-apply:" + adminUserId;
            if (!tryClaim(eventKey)) {
                log.info("退款 {} 的管理员 {} 申请通知已处理过，跳过重复消费", refund.getId_wsh(), adminUserId);
                continue;
            }
            try {
                Notification notification = new Notification();
                notification.setUser_id_wsh(adminUserId);
                notification.setSender_id_wsh(order.getOwner_id_wsh());
                notification.setTitle_wsh("新的退款申请待审核");
                notification.setContent_wsh("用户「" + ownerName + "」对订单 " + orderNoText
                        + " 发起了退款申请，金额 ¥" + amountText + "，原因：" + reasonText
                        + "。请前往退款管理审核。");
                notification.setType_wsh("refund_admin");
                notification.setRelated_id_wsh(refund.getId_wsh());
                notification.setIs_read_wsh(0);
                notification.setCreated_at_wsh(LocalDateTime.now());
                notification.setDeleted_wsh(0);
                notificationService.create(notification);
            } catch (Exception e) {
                releaseClaim(eventKey);
                throw e;
            }
        }
    }

    /**
     * 给订单所属商家发送退款申请/自动退款通知。
     */
    private void notifyMerchant(Refund refund, PetOrder order, boolean pendingAudit) {
        if (order.getMerchant_id_wsh() == null) {
            log.warn("订单 {} 缺少商家，退款申请商家通知跳过", order.getId_wsh());
            return;
        }
        Merchant merchant = merchantMapper.selectById(order.getMerchant_id_wsh());
        if (merchant == null || merchant.getUser_id_wsh() == null) {
            log.warn("商家不存在或未绑定账号，退款申请商家通知跳过: merchantId={}", order.getMerchant_id_wsh());
            return;
        }

        String eventKey = refund.getId_wsh() + ":merchant-apply";
        if (!tryClaim(eventKey)) {
            log.info("退款 {} 的商家申请通知已处理过，跳过重复消费", refund.getId_wsh());
            return;
        }

        try {
            String ownerName = resolveOwnerName(order.getOwner_id_wsh());
            String amountText = amountText(refund);
            String orderNoText = orderNoText(refund, order);
            String reasonText = reasonText(refund);

            Notification notification = new Notification();
            notification.setUser_id_wsh(merchant.getUser_id_wsh());
            notification.setSender_id_wsh(order.getOwner_id_wsh());
            notification.setTitle_wsh(pendingAudit ? "用户发起退款申请" : "订单已自动退款");
            notification.setContent_wsh(pendingAudit
                    ? "用户「" + ownerName + "」对订单 " + orderNoText + " 发起了退款申请，金额 ¥" + amountText
                            + "，原因：" + reasonText + "。请前往「退款处理」查看并提交申诉理由。"
                    : "用户「" + ownerName + "」对订单 " + orderNoText + " 发起了退款，该订单尚未送达门店，系统已自动退款 ¥"
                            + amountText + "，原因：" + reasonText + "。");
            notification.setType_wsh("refund");
            notification.setRelated_id_wsh(refund.getId_wsh());
            notification.setIs_read_wsh(0);
            notification.setCreated_at_wsh(LocalDateTime.now());
            notification.setDeleted_wsh(0);
            notificationService.create(notification);
        } catch (Exception e) {
            releaseClaim(eventKey);
            throw e;
        }
    }

    private String amountText(Refund refund) {
        return refund.getAmount_wsh() != null ? refund.getAmount_wsh().toPlainString() : "0.00";
    }

    private String orderNoText(Refund refund, PetOrder order) {
        if (refund.getOrder_no_wsh() != null && !refund.getOrder_no_wsh().isBlank()) {
            return refund.getOrder_no_wsh();
        }
        return order.getOrder_no_wsh() != null ? order.getOrder_no_wsh() : "";
    }

    private String reasonText(Refund refund) {
        return refund.getReason_wsh() != null && !refund.getReason_wsh().isBlank()
                ? refund.getReason_wsh()
                : "用户未填写原因";
    }

    /** 优先展示用户昵称，其次用户名，都为空时退回用户ID。 */
    private String resolveOwnerName(Long ownerId) {
        if (ownerId == null) return "未知用户";
        User owner = userMapper.selectById(ownerId);
        if (owner != null) {
            if (owner.getNickname_wsh() != null && !owner.getNickname_wsh().isBlank()) {
                return owner.getNickname_wsh();
            }
            if (owner.getUsername_wsh() != null && !owner.getUsername_wsh().isBlank()) {
                return owner.getUsername_wsh();
            }
        }
        return "用户#" + ownerId;
    }

    /**
     * 抢占幂等占位。
     *
     * @param eventKey 业务事件键
     * @return true 表示首次处理；false 表示已处理过
     */
    private boolean tryClaim(String eventKey) {
        try {
            consumeLogMapper.insertClaim(CONSUMER, eventKey);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    /**
     * 释放幂等占位（业务处理失败时调用，避免事件被永久判为已处理）。
     *
     * @param eventKey 业务事件键
     */
    private void releaseClaim(String eventKey) {
        try {
            consumeLogMapper.releaseClaim(CONSUMER, eventKey);
        } catch (Exception e) {
            log.warn("释放消费台账失败: consumer={}, eventKey={}", CONSUMER, eventKey, e);
        }
    }
}
