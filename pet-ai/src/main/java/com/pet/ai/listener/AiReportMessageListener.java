package com.pet.ai.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.ai.service.AiReportService;
import com.pet.config.RabbitMQConfig;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 消费 ai.report 队列，异步生成订单完成后的寄养总结报告，并通知宠物主到宠物档案查看。
 * 幂等：订单 final_report_generated_wsh 已为 1 时直接跳过；消费失败 nack 进死信队列。
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class AiReportMessageListener {

    private final AiReportService aiReportService;
    private final OrderMapper orderMapper;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_AI_REPORT)
    public void handle(String payload, Message message, Channel channel) {
        long tag = message.getMessageProperties().getDeliveryTag();
        try {
            JsonNode node = objectMapper.readTree(payload);
            Long orderId = node.path("orderId").asLong();
            PetOrder order = orderId > 0 ? orderMapper.selectById(orderId) : null;
            if (order != null && !Integer.valueOf(1).equals(order.getFinal_report_generated_wsh())) {
                aiReportService.generateBoardingReportInternal(
                        order.getPet_id_wsh(), order.getKeeper_id_wsh(), orderId);
                order.setFinal_report_generated_wsh(1);
                orderMapper.updateById(order);
                notifyOwner(order);
            }
            channel.basicAck(tag, false);
        } catch (Exception e) {
            log.error("生成寄养总结报告失败, payload={}", payload, e);
            try {
                channel.basicNack(tag, false, false);
            } catch (Exception nackError) {
                log.warn("AI 报告消息 nack 失败", nackError);
            }
        }
    }

    private void notifyOwner(PetOrder order) {
        if (order.getOwner_id_wsh() == null) {
            return;
        }
        try {
            Notification n = new Notification();
            n.setUser_id_wsh(order.getOwner_id_wsh());
            n.setTitle_wsh("寄养总结报告已生成");
            n.setContent_wsh("订单「" + order.getOrder_no_wsh() + "」的寄养总结已生成，可在宠物档案中查看。");
            n.setType_wsh("ai_report");
            n.setRelated_id_wsh(order.getPet_id_wsh());
            n.setIs_read_wsh(0);
            notificationService.create(n);
        } catch (Exception e) {
            // 通知失败不影响报告本身
            log.warn("发送报告生成通知失败, 订单={}", order.getId_wsh(), e);
        }
    }
}
