package com.pet.mq;

import lombok.RequiredArgsConstructor;
import com.pet.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 业务消息通过 pet.direct 交换机投递，延迟和死信路由由 RabbitMQConfig 声明。
 */
@Component
@RequiredArgsConstructor
public class MessageSender {

    private static final Logger log = LoggerFactory.getLogger(MessageSender.class);
    private final RabbitTemplate rabbitTemplate;

    /**
     * 【订单支付超时事件（延迟消息）】
     *
     * 业务作用：
     * 订单创建后发送延迟消息，若在 TTL（15分钟）内未支付则自动取消订单。
     *
     * 触发时机：
     * 订单创建成功后立即发送到延迟队列。
     *
     * 消息流：
     * sendOrderPaymentTimeout
     *   ↓ queue: order.payment.timeout.delay (TTL=15min)
     *   ↓ DLX → pet.direct
     *   ↓ queue: order.payment.timeout
     *   ↓ OrderService.cancelPendingOrderIfPaymentTimeout()
     *
     * @param orderNo 订单号
     */
    public void sendOrderPaymentTimeout(String orderNo) {
        log.info("发送订单支付超时事件: {}", orderNo);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT,
                RabbitMQConfig.QUEUE_ORDER_PAYMENT_TIMEOUT_DELAY, orderNo);
    }

    /**
     * 【订单接单超时事件（延迟消息）】
     *
     * 业务作用：
     * 用户支付后发送延迟消息，若在 TTL（30分钟）内商家/看护者未接单则自动确认接单。
     *
     * 触发时机：
     * 订单支付成功后立即发送到延迟队列。
     *
     * 消息流：
     * sendOrderAcceptTimeout
     *   ↓ queue: order.accept.timeout.delay (TTL=30min)
     *   ↓ DLX → pet.direct
     *   ↓ queue: order.accept.timeout
     *   ↓ OrderService.autoAcceptPaidOrderIfTimeout()
     *
     * @param orderNo 订单号
     */
    public void sendOrderAcceptTimeout(String orderNo) {
        log.info("发送订单接单超时事件: {}", orderNo);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT,
                RabbitMQConfig.QUEUE_ORDER_ACCEPT_TIMEOUT_DELAY, orderNo);
    }

    /**
     * 【订单退款事件】
     *
     * 业务作用：
     * 订单退款处理时发送异步通知。
     *
     * 触发时机：
     * 退款申请通过后。
     *
     * 消费者：
     * OrderRefundCompleteListener.handleOrderRefund() — 返券、发退款通知。
     *
     * @param refundId 退款单 ID
     */
    public void sendOrderRefund(String refundId) {
        log.info("发送订单退款事件: {}", refundId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT,
                RabbitMQConfig.QUEUE_ORDER_REFUND, refundId);
    }

    /**
     * 【订单直接退款完成通知事件】
     *
     * 业务作用：商家拒单、无人可分配自动取消等直接退款（无退款单）成功后，
     * 异步通知订单主人退款已完成。
     *
     * 触发时机：OrderService.refundPaidOrder() 转账成功后（事务提交后投递）。
     *
     * 消费者：
     * OrderRefundNotifyListener.handleOrderRefundNotify() — 创建退款完成站内通知并推送 SSE。
     *
     * @param orderId 订单 ID
     */
    public void sendOrderRefundNotify(Long orderId) {
        log.info("发送订单退款完成通知事件: {}", orderId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT,
                RabbitMQConfig.QUEUE_ORDER_REFUND_NOTIFY, String.valueOf(orderId));
    }

    /**
     * 【用户发起退款申请事件】
     *
     * 业务作用：用户提交退款申请后异步通知订单所属商家（谁、哪笔订单、金额、原因），
     * 商家可在退款处理页查看并提交申诉理由。
     *
     * 触发时机：RefundServiceImpl.createRefund() 事务提交后。
     *
     * 消费者：
     * OrderRefundApplyListener.handleOrderRefundApply() — 给商家账号创建站内通知并推送 SSE。
     *
     * @param refundId 退款单 ID
     */
    public void sendOrderRefundApply(String refundId) {
        log.info("发送退款申请商家通知事件: {}", refundId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT,
                RabbitMQConfig.QUEUE_ORDER_REFUND_APPLY, refundId);
    }

    /**
     * 【AI 报告生成事件】
     *
     * 业务作用：
     * 订单完成后触发 AI 报告生成，由独立的 AI 消费者处理。
     *
     * 触发时机：
     * OrderFulfillmentService.completeOrder() 订单完成时。
     *
     * 消费者：
     * pet-ai 的 AiReportMessageListener：生成寄养总结报告并通知宠物主。
     *
     * 消息载荷：{"orderId": 123}
     *
     * @param payload JSON 格式的负载
     */
    public void sendAiReport(String payload) {
        log.info("发送 AI 报告事件: {}", payload);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT,
                RabbitMQConfig.QUEUE_AI_REPORT, payload);
    }

    /**
     * 【投诉处理事件】
     *
     * 业务作用：
     * 投诉审核通过后触发异步处理（通知投诉双方处理结果等）。
     *
     * 触发时机：
     * ComplaintService.approve() 审核通过时。
     *
     * 消费者：
     * ComplaintProcessListener.handleComplaintProcess()
     *
     * @param complaintId 投诉记录 ID
     */
    public void sendComplaintProcess(Long complaintId) {
        log.info("发送投诉处理事件: {}", complaintId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT,
                RabbitMQConfig.QUEUE_COMPLAINT_PROCESS, complaintId.toString());
    }

    /**
     * 【公告通知事件】
     *
     * 业务作用：
     * 公告创建/更新后，把公告ID投递到 MQ，由消费者在后台为该公告
     * 批量生成全量用户通知，避免同步插入阻塞发公告请求。
     *
     * 触发时机：
     * NoticeServiceImpl.create()
     * NoticeServiceImpl.update() 调用时。
     *
     * 消费者：
     * NoticeNotificationListener.handleNoticeNotification()
     *
     * @param noticeId 公告 ID
     */
    public void sendNoticeNotification(Long noticeId){
        log.info("发送通知事件: {}", noticeId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT,
                RabbitMQConfig.QUEUE_NOTICE_NOTIFICATION, noticeId.toString());
    }

    /**
     * 【照护动态更新事件】
     *
     * 业务作用：
     * 照护师上传每日动态（护理记录）后，异步通知订单对应的宠物主。
     *
     * 触发时机：
     * OrderFulfillmentServiceImpl.createTimelineRecord() / createTimelineRecordWithFiles()
     * 事务提交之后。
     *
     * 消费者：
     * CareRecordNotificationListener.handleCareRecordNotification()
     *
     * @param recordId 护理记录 ID
     */
    public void sendCareRecordNotification(Long recordId) {
        if (recordId == null) {
            return;
        }
        log.info("发送照护动态通知事件: {}", recordId);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT,
                RabbitMQConfig.QUEUE_CARE_RECORD_NOTIFY, recordId.toString());
    }
}
