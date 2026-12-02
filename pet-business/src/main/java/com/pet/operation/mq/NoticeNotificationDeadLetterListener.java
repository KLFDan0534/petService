package com.pet.operation.mq;

import com.pet.config.RabbitMQConfig;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NoticeNotificationDeadLetterListener {

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NOTICE_NOTIFICATION_DEAD_LETTER)
    public void handleNoticeNotificationDead(String noticeId, Message message, Channel channel){

        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            if (noticeId == null || noticeId.isBlank()) {
                log.error("通知死信的消息体为空，直接确认丢弃");
                return;
            }
            log.info("通知死信已记录, Id: {}", noticeId);
        } catch (Exception e) {
            log.error("处理通知死信失败: {}", noticeId, e);
        } finally {
            // 只在这里 ack 一次：同一 deliveryTag 二次 ack 会让 broker 关闭 channel
            // 死信消费者必须 ack，不能 nack（nack 会循环）
            try { channel.basicAck(deliveryTag, false); }
            catch (Exception e) { log.error("通知死信 ack 失败，消息将重投: {}", noticeId, e); }
        }
    }
}
