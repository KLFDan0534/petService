package com.pet.mq.listener;

import com.pet.config.RabbitMQConfig;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 【消费者】message.send 队列
 *
 * 生产者：MessageSender.sendMessage()，在聊天消息/系统通知发送时投递。
 * 业务作用：当前仅记录日志并确认消息，属于占位消费者。
 * 异常处理：处理失败时 nack 且不重新入队，避免消息死循环。
 */
@Slf4j
@Component
public class MessageSendListener {

    /**
     * 消费消息发送事件。
     *
     * @param payload 消息内容
     * @param message AMQP 消息
     * @param channel RabbitMQ 信道
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_MESSAGE_SEND)
    public void handleMessageSend(String payload, Message message, Channel channel) {
        try {
            log.info("消息发送: {}", payload);
            channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
        } catch (Exception e) {
            log.error("处理消息发送失败: {}", payload, e);
            try { channel.basicNack(message.getMessageProperties().getDeliveryTag(), false, false); } catch (Exception ignored) {}
        }
    }
}
