package com.pet.order.mq;

import com.pet.config.RabbitMQConfig;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.operation.service.RoleRecipientResolver;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 退款完成事件死信队列监听器。
 * <p>
 * 业务作用：order.refund 处理失败进入死信后，提醒平台客服人工核查退款单，
 * 避免退款消息静默丢失无人跟进。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderRefundCompletedDeadLetterListener {

    private final RoleRecipientResolver roleRecipientResolver;
    private final NotificationService notificationService;

    // 处理退款后的死信消息
    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_REFUND_COMPLETED_DEAD_LETTER)
    public void handleRefundCompletedDead(String refundId, Message message, Channel channel) {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            if (refundId == null || refundId.isBlank()) {
                log.error("退款后的死信消息退款id为空,直接丢弃");
                return;
            }
            log.info("退款后的死信消息处理，退款id：{}", refundId);
            notifyCustomerService(refundId);
        } catch (Exception e) {
            log.error("退款后的死信消息处理失败，退款id：{}", refundId, e);
        } finally {
            try {
                channel.basicAck(deliveryTag, false);
            } catch (Exception e) {
                // ack 失败意味着消息会重投，与业务失败（消息已丢弃）处置方向相反，日志需区分
                log.error("退款死信 ack 失败，消息将重投，退款id：{}", refundId, e);
            }
        }
    }

    private void notifyCustomerService(String refundId) {
        List<Long> csUserIds = roleRecipientResolver.findActiveUserIdsByRole("CUSTOMER_SERVICE");
        if (csUserIds.isEmpty()) {
            log.warn("未找到可通知的客服，退款死信提醒跳过，退款id：{}", refundId);
            return;
        }
        Long relatedId = null;
        try {
            relatedId = Long.valueOf(refundId.trim());
        } catch (NumberFormatException ignored) {
            // 非数字退款单号仍可提醒，只是不关联业务 ID
        }
        for (Long userId : csUserIds) {
            Notification notification = new Notification();
            notification.setUser_id_wsh(userId);
            notification.setTitle_wsh("退款异常待处理");
            notification.setContent_wsh("退款单「" + refundId + "」的退款完成通知处理失败，请尽快人工核查处理。");
            notification.setType_wsh("system");
            notification.setRelated_id_wsh(relatedId);
            notification.setIs_read_wsh(0);
            notificationService.create(notification);
        }
    }
}
