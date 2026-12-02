package com.pet.mq.listener;

import com.pet.config.RabbitMQConfig;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 【消费者】ai.report 队列（备用日志消费者）
 *
 * 生产者：MessageSender.sendAiReport()，在订单完成时投递 JSON 负载。
 * 业务作用：本类只记录日志。AI 报告的真实生成由 pet-ai 模块的
 * OrderCompletedReportListener 通过 Spring 事务事件（@TransactionalEventListener）
 * 完成，不消费本队列。
 * 异常处理：处理失败时 nack 且不重新入队，避免消息死循环。
 */
@Slf4j
@Component
public class AiReportListener {

    /**
     * 消费 AI 报告事件（仅记录日志）。
     *
     * @param payload JSON 负载
     * @param message AMQP 消息
     * @param channel RabbitMQ 信道
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_AI_REPORT)
    public void handleAiReport(String payload, Message message, Channel channel) {
        try {
            log.info("AI 报告已生成: {}", payload);
            channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
        } catch (Exception e) {
            log.error("处理 AI 报告失败: {}", payload, e);
            try { channel.basicNack(message.getMessageProperties().getDeliveryTag(), false, false); } catch (Exception ignored) {}
        }
    }
}
