package com.pet.mq.listener;

import com.pet.config.RabbitMQConfig;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 【消费者】order.cancel 队列
 *
 * 生产者：MessageSender.sendOrderCancel()，在 OrderService.cancelOrder()
 * 或超时自动取消时投递。
 * 业务作用：当前仅记录日志并确认消息，属于占位消费者。
 * 异常处理：处理失败时 nack 且不重新入队，避免消息死循环。
 */
@Slf4j
@Component
public class OrderCancelListener {

    /**
     * 消费订单取消事件。
     *
     * @param orderNo 订单号（消息体）
     * @param message AMQP 消息
     * @param channel RabbitMQ 信道
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_CANCEL)
    public void handleOrderCancel(String orderNo, Message message, Channel channel) {
        try {
            log.info("订单已取消: {}", orderNo);
            channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
        } catch (Exception e) {
            log.error("处理订单取消失败: {}", orderNo, e);
            try { channel.basicNack(message.getMessageProperties().getDeliveryTag(), false, false); } catch (Exception ignored) {}
        }
    }
}
