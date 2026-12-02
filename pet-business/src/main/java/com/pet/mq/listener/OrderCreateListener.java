package com.pet.mq.listener;

import com.pet.config.RabbitMQConfig;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 【消费者】order.create 队列
 *
 * 生产者：MessageSender.sendOrderCreate()，在 OrderService.createOrder() 成功后投递。
 * 业务作用：当前仅记录日志并确认消息，属于占位消费者；后续要扩展订单创建后的异步动作
 * （如发券、发通知、写审计）时，直接在本方法内补充即可，不需要新增接口或改动其他类。
 * 异常处理：处理失败时 nack 且不重新入队，避免消息死循环。
 */
@Slf4j
@Component
public class OrderCreateListener {

    /**
     * 消费订单创建事件。
     *
     * @param orderNo 订单号（消息体）
     * @param message AMQP 消息
     * @param channel RabbitMQ 信道
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_CREATE)
    public void handleOrderCreate(String orderNo, Message message, Channel channel) {
        try {
            log.info("订单已创建: {}", orderNo);
            channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
        } catch (Exception e) {
            log.error("处理订单创建失败: {}", orderNo, e);
            try { channel.basicNack(message.getMessageProperties().getDeliveryTag(), false, false); } catch (Exception ignored) {}
        }
    }
}
