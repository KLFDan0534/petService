package com.pet.order.mq;

import com.pet.common.OrderStatus;
import com.pet.config.RabbitMQConfig;
import com.pet.customer.mapper.MqConsumeLogMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 【消费者】order.refund.notify 队列
 *
 * 业务作用：消费商家拒单、无人可分配自动取消等直接退款路径投递的订单 ID，
 * 为订单主人创建「退款完成通知」站内通知（SSE 实时推送由通知服务负责）。
 *
 * 调用链：
 * OrderServiceImpl.refundPaidOrder()
 *   ↓ 事务提交后
 * MessageSender.sendOrderRefundNotify(orderId)
 *   ↓
 * 本类 handleOrderRefundNotify(orderId)
 *
 * 异常处理：处理失败 nack 且不重新入队，由 DLX 转入 order.refund.notify.dead。
 * 注意事项：消息只携带订单 ID，订单号/主人以数据库当前值为准；通过消费台账保证同一订单只通知一次。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderRefundNotifyListener {

    /** 消费台账里的消费者标识，与队列语义对齐 */
    private static final String CONSUMER = "order-refund-notify";

    private final OrderMapper orderMapper;
    private final NotificationService notificationService;
    private final MqConsumeLogMapper consumeLogMapper;

    /**
     * 消费订单直接退款完成事件（MQ 入口）。
     *
     * @param orderIdStr 订单 ID（消息体，字符串形式）
     * @param message AMQP 消息
     * @param channel RabbitMQ 信道
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_REFUND_NOTIFY)
    public void handleOrderRefundNotify(String orderIdStr, Message message, Channel channel) {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            log.info("订单直接退款完成通知: {}", orderIdStr);
            process(orderIdStr);
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理订单直接退款完成通知失败，将转入死信队列: {}", orderIdStr, e);
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (Exception nackError) {
                log.error("订单直接退款完成通知 nack 失败: {}", orderIdStr, nackError);
            }
        }
    }

    /**
     * 按订单 ID 查询主人并创建退款完成通知。
     *
     * 订单不存在、不是已取消状态或缺少主人时静默跳过；通知创建失败时释放幂等占位并抛出，
     * 由监听器 nack 转入死信队列，避免消息被确认后通知永久丢失。
     */
    private void process(String orderIdStr) {
        if (orderIdStr == null || orderIdStr.isBlank()) {
            log.warn("收到空的订单退款完成通知消息载荷");
            return;
        }
        Long orderId;
        try {
            orderId = Long.valueOf(orderIdStr.trim());
        } catch (NumberFormatException e) {
            log.warn("订单退款完成通知载荷不是合法订单 ID: {}", orderIdStr);
            return;
        }

        PetOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            log.warn("订单不存在，退款完成通知跳过: orderId={}", orderId);
            return;
        }
        if (!OrderStatus.CANCELLED.equals(order.getStatus_wsh())) {
            log.warn("订单 {} 状态为 {}，非 CANCELLED，跳过直接退款通知", orderId, order.getStatus_wsh());
            return;
        }
        Long userId = order.getOwner_id_wsh();
        if (userId == null) {
            log.warn("订单 {} 缺少主人，退款完成通知跳过", orderId);
            return;
        }

        String eventKey = orderId + ":direct-refund";
        if (!tryClaim(eventKey)) {
            log.info("订单 {} 的直接退款完成通知已处理过，跳过重复消费", orderId);
            return;
        }

        try {
            Notification notification = new Notification();
            notification.setUser_id_wsh(userId);
            notification.setTitle_wsh("退款完成通知");
            notification.setContent_wsh("您的订单「" + order.getOrder_no_wsh() + "」退款已完成，请登录网站查看详细信息。");
            notification.setType_wsh("refund_result");
            notification.setRelated_id_wsh(orderId);
            notification.setIs_read_wsh(0);
            notification.setCreated_at_wsh(LocalDateTime.now());
            notification.setDeleted_wsh(0);
            notificationService.create(notification);
        } catch (Exception e) {
            releaseClaim(eventKey);
            throw e;
        }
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
