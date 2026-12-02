package com.pet.order.mq;

import com.pet.config.RabbitMQConfig;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OrderRefundCompletedDeadLetterListener {

    // 处理退款后的死信消息
    //TODO 需要发送给客服处理,还需给客服增加一个处理死信队列的按钮
    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_REFUND_COMPLETED_DEAD_LETTER)
    public void handleRefundCompletedDead(String refundId, Message message, Channel channel) {

        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            if (refundId == null || refundId.isBlank()) {
                log.error("退款后的死信消息退款id为空,直接丢弃");
                return;
            }
            log.info("退款后的死信消息处理，退款id：{}", refundId);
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
}
