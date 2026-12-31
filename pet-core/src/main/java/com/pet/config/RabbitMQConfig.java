package com.pet.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 声明业务队列、延迟队列、死信队列及其与直连交换机的绑定。
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_DIRECT = "pet.direct";
    public static final String QUEUE_ORDER_CREATE = "order.create";
    public static final String QUEUE_ORDER_CANCEL = "order.cancel";
    public static final String QUEUE_ORDER_REFUND_COMPLETED_DEAD_LETTER = "order.refund.completed.dead";
    public static final String QUEUE_ORDER_PAYMENT_TIMEOUT_DELAY = "order.payment.timeout.delay";
    public static final String QUEUE_ORDER_PAYMENT_TIMEOUT = "order.payment.timeout";
    public static final String QUEUE_ORDER_ACCEPT_TIMEOUT_DELAY = "order.accept.timeout.delay";
    public static final String QUEUE_ORDER_ACCEPT_TIMEOUT = "order.accept.timeout";
    public static final String QUEUE_ORDER_REFUND = "order.refund";
    public static final String QUEUE_ORDER_REFUND_NOTIFY = "order.refund.notify";
    public static final String QUEUE_ORDER_REFUND_NOTIFY_DEAD = "order.refund.notify.dead";
    public static final String QUEUE_ORDER_REFUND_APPLY = "order.refund.apply";
    public static final String QUEUE_ORDER_REFUND_APPLY_DEAD = "order.refund.apply.dead";
    public static final String QUEUE_MESSAGE_SEND = "message.send";
    public static final String QUEUE_AI_REPORT = "ai.report";
    public static final String QUEUE_AI_REPORT_DEAD = "ai.report.dead";
    public static final String QUEUE_NOTICE_NOTIFICATION = "notice.notification";
    public static final String QUEUE_NOTICE_NOTIFICATION_DEAD_LETTER = "notice.notification.dead";
    public static final String QUEUE_COMPLAINT_PROCESS = "complaint.process";
    public static final String QUEUE_CARE_RECORD_NOTIFY = "care.record.notify";
    public static final String QUEUE_CARE_RECORD_NOTIFY_DEAD = "care.record.notify.dead";
    public static final int ORDER_PAYMENT_TIMEOUT_TTL_MS = 15 * 60 * 1000;
    public static final int ORDER_ACCEPT_TIMEOUT_TTL_MS = 30 * 60 * 1000;

    /**
     * 创建pet.direct直连交换机
     * @return 直连交换机实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public DirectExchange directExchange() {
        return new DirectExchange(EXCHANGE_DIRECT);
    }


    /**
     * 创建order.create持久化队列
     * @return 队列实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Queue orderCreateQueue() { return new Queue(QUEUE_ORDER_CREATE, true); }

    /**
     * 创建order.cancel持久化队列
     * @return 队列实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Queue orderCancelQueue() { return new Queue(QUEUE_ORDER_CANCEL, true); }


    /**
     * 创建order.payment.timeout.delay延迟队列，消息TTL为15分钟
     * 过期后的消息会通过死信转发到同一交换机下的order.payment.timeout队列
     *
     * @return 配置完成的队列实例
     */
    @Bean
    public Queue orderPaymentTimeoutDelayQueue() {
        return QueueBuilder.durable(QUEUE_ORDER_PAYMENT_TIMEOUT_DELAY)
            .ttl(ORDER_PAYMENT_TIMEOUT_TTL_MS)
            .deadLetterExchange(EXCHANGE_DIRECT)
            .deadLetterRoutingKey(QUEUE_ORDER_PAYMENT_TIMEOUT) // 死信转到真实消费队列
            .build();
    }

    /**
     * 创建order.payment.timeout持久化队列，用于接收延迟队列TTL过期后转发过来的死信消息
     *
     * @return 队列实例
     */
    @Bean
    public Queue orderPaymentTimeoutQueue() { return new Queue(QUEUE_ORDER_PAYMENT_TIMEOUT, true); }

    /**
     * 创建order.accept.timeout.delay延迟队列，消息TTL为30分钟
     * 过期后的消息会通过死信转发到同一交换机下的order.accept.timeout队列
     *
     * @return 配置完成的队列实例
     */
    @Bean
    public Queue orderAcceptTimeoutDelayQueue() {
        return QueueBuilder.durable(QUEUE_ORDER_ACCEPT_TIMEOUT_DELAY)
            .ttl(ORDER_ACCEPT_TIMEOUT_TTL_MS)
            .deadLetterExchange(EXCHANGE_DIRECT)
            .deadLetterRoutingKey(QUEUE_ORDER_ACCEPT_TIMEOUT) // 死信转到真实消费队列
            .build();
    }

    /**
     * 创建order.accept.timeout持久化队列，用于接收接单延迟队列TTL过期后转发过来的死信消息
     *
     * @return 队列实例
     */
    @Bean
    public Queue orderAcceptTimeoutQueue() { return new Queue(QUEUE_ORDER_ACCEPT_TIMEOUT, true); }

    /**
     * 创建order.refund持久化队列
     * @return 队列实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Queue orderRefundQueue() {
        return QueueBuilder.durable(QUEUE_ORDER_REFUND)
            .deadLetterExchange(EXCHANGE_DIRECT)
            .deadLetterRoutingKey(QUEUE_ORDER_REFUND_COMPLETED_DEAD_LETTER)
            .build();
    }

    /**
     * 创建order.refund持久化队列的死信队列
     * @return 队列实例
     * @author: wsh
     * @date: 2026/11/25 11:45
     */
    @Bean
    public Queue orderRefundDeadLetterQueue() {
        return QueueBuilder.durable(QUEUE_ORDER_REFUND_COMPLETED_DEAD_LETTER)
            .maxLength(10000)
            .overflow(QueueBuilder.Overflow.rejectPublish)  // 溢满时拒绝接收新的消息
            .build();
    }

    /**
     * 创建order.refund.notify持久化队列
     *
     * 商家拒单、无人可分配自动取消等直接退款路径没有退款单，退款转账成功后
     * 投递订单ID，由消费者异步创建站内通知并推送 SSE。
     *
     * @return 队列实例
     */
    @Bean
    public Queue orderRefundNotifyQueue() {
        return QueueBuilder.durable(QUEUE_ORDER_REFUND_NOTIFY)
            .deadLetterExchange(EXCHANGE_DIRECT)
            .deadLetterRoutingKey(QUEUE_ORDER_REFUND_NOTIFY_DEAD)
            .maxLength(10000)
            .overflow(QueueBuilder.Overflow.rejectPublish)
            .build();
    }

    /**
     * 创建order.refund.notify的死信队列
     * @return 队列实例
     */
    @Bean
    public Queue orderRefundNotifyDeadQueue() { return new Queue(QUEUE_ORDER_REFUND_NOTIFY_DEAD, true); }

    /**
     * 创建order.refund.apply持久化队列
     *
     * 用户提交退款申请后投递退款单ID，由消费者异步通知订单所属商家（谁、哪笔订单、金额、原因）。
     *
     * @return 队列实例
     */
    @Bean
    public Queue orderRefundApplyQueue() {
        return QueueBuilder.durable(QUEUE_ORDER_REFUND_APPLY)
            .deadLetterExchange(EXCHANGE_DIRECT)
            .deadLetterRoutingKey(QUEUE_ORDER_REFUND_APPLY_DEAD)
            .maxLength(10000)
            .overflow(QueueBuilder.Overflow.rejectPublish)
            .build();
    }

    /**
     * 创建order.refund.apply的死信队列
     * @return 队列实例
     */
    @Bean
    public Queue orderRefundApplyDeadQueue() { return new Queue(QUEUE_ORDER_REFUND_APPLY_DEAD, true); }

    /**
     * 创建message.send持久化队列
     * @return 队列实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Queue messageSendQueue() { return new Queue(QUEUE_MESSAGE_SEND, true); }

    /**
     * 创建ai.report持久化队列
     * @return 队列实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Queue aiReportQueue() {
        return QueueBuilder.durable(QUEUE_AI_REPORT)
            .deadLetterExchange(EXCHANGE_DIRECT)
            .deadLetterRoutingKey(QUEUE_AI_REPORT_DEAD)
            .build();
    }

    @Bean
    public Queue aiReportDeadQueue() { return new Queue(QUEUE_AI_REPORT_DEAD, true); }

    /**
     * 创建notice.notification持久化队列
     * @return 队列实例
     * @author: wsh
     * @date: 2026/10/07 21:44
     */
    @Bean
    public Queue noticeNotificationQueue() {
        return QueueBuilder.durable(QUEUE_NOTICE_NOTIFICATION)
            .deadLetterExchange(EXCHANGE_DIRECT)
            .deadLetterRoutingKey(QUEUE_NOTICE_NOTIFICATION_DEAD_LETTER)
            .maxLength(10000)
            .overflow(QueueBuilder.Overflow.rejectPublish)
            .build();
    }

    @Bean
    public Queue noticeNotificationDeadLetterQueue() { return new Queue(QUEUE_NOTICE_NOTIFICATION_DEAD_LETTER, true); }

    /**
     * 创建complaint.process持久化队列
     * @return 队列实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Queue complaintProcessQueue() { return new Queue(QUEUE_COMPLAINT_PROCESS, true); }

    /**
     * 照护动态通知队列：照护师上传每日动态后异步通知订单宠物主，失败转入死信队列
     * @return 队列实例
     */
    @Bean
    public Queue careRecordNotifyQueue() {
        return QueueBuilder.durable(QUEUE_CARE_RECORD_NOTIFY)
            .deadLetterExchange(EXCHANGE_DIRECT)
            .deadLetterRoutingKey(QUEUE_CARE_RECORD_NOTIFY_DEAD)
            .maxLength(10000)
            .overflow(QueueBuilder.Overflow.rejectPublish)
            .build();
    }

    @Bean
    public Queue careRecordNotifyDeadQueue() { return new Queue(QUEUE_CARE_RECORD_NOTIFY_DEAD, true); }

    /**
     * 将order.create队列绑定到直连交换机，路由key为order.create
     * @return 绑定关系实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Binding orderCreateBinding() {
        return BindingBuilder.bind(orderCreateQueue()).to(directExchange()).with(QUEUE_ORDER_CREATE);
    }

    /**
     * 将order.cancel队列绑定到直连交换机，路由key为order.cancel
     * @return 绑定关系实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Binding orderCancelBinding() {
        return BindingBuilder.bind(orderCancelQueue()).to(directExchange()).with(QUEUE_ORDER_CANCEL);
    }

    /**
     * 将退款完成事件的死信队列绑定到直连交换机
     * @return 绑定关系实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Binding orderRefundDeadBinding() {
        return BindingBuilder.bind(orderRefundDeadLetterQueue()).to(directExchange()).with(QUEUE_ORDER_REFUND_COMPLETED_DEAD_LETTER);
    }

    /**
     * 将order.payment.timeout.delay延迟队列绑定到直连交换机
     * 路由key为order.payment.timeout.delay
     *
     * @return 绑定关系实例
     */
    @Bean
    public Binding orderPaymentTimeoutDelayBinding() {
        return BindingBuilder.bind(orderPaymentTimeoutDelayQueue()).to(directExchange()).with(QUEUE_ORDER_PAYMENT_TIMEOUT_DELAY);
    }

    /**
     * 将order.payment.timeout队列绑定到直连交换机
     * 路由key为order.payment.timeout
     *
     * @return 绑定关系实例
     */
    @Bean
    public Binding orderPaymentTimeoutBinding() {
        return BindingBuilder.bind(orderPaymentTimeoutQueue()).to(directExchange()).with(QUEUE_ORDER_PAYMENT_TIMEOUT);
    }

    /**
     * 将order.accept.timeout.delay延迟队列绑定到直连交换机
     * 路由key为order.accept.timeout.delay
     *
     * @return 绑定关系实例
     */
    @Bean
    public Binding orderAcceptTimeoutDelayBinding() {
        return BindingBuilder.bind(orderAcceptTimeoutDelayQueue()).to(directExchange()).with(QUEUE_ORDER_ACCEPT_TIMEOUT_DELAY);
    }

    /**
     * 将order.accept.timeout队列绑定到直连交换机
     * 路由key为order.accept.timeout
     *
     * @return 绑定关系实例
     */
    @Bean
    public Binding orderAcceptTimeoutBinding() {
        return BindingBuilder.bind(orderAcceptTimeoutQueue()).to(directExchange()).with(QUEUE_ORDER_ACCEPT_TIMEOUT);
    }

    /**
     * 将order.refund队列绑定到直连交换机，路由key为order.refund
     * @return 绑定关系实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Binding orderRefundBinding() {
        return BindingBuilder.bind(orderRefundQueue()).to(directExchange()).with(QUEUE_ORDER_REFUND);
    }

    /**
     * 将order.refund.notify队列绑定到直连交换机，路由key为order.refund.notify
     * @return 绑定关系实例
     */
    @Bean
    public Binding orderRefundNotifyBinding() {
        return BindingBuilder.bind(orderRefundNotifyQueue()).to(directExchange()).with(QUEUE_ORDER_REFUND_NOTIFY);
    }

    /**
     * 将order.refund.notify.dead死信队列绑定到直连交换机
     * @return 绑定关系实例
     */
    @Bean
    public Binding orderRefundNotifyDeadBinding() {
        return BindingBuilder.bind(orderRefundNotifyDeadQueue()).to(directExchange()).with(QUEUE_ORDER_REFUND_NOTIFY_DEAD);
    }

    /**
     * 将order.refund.apply队列绑定到直连交换机，路由key为order.refund.apply
     * @return 绑定关系实例
     */
    @Bean
    public Binding orderRefundApplyBinding() {
        return BindingBuilder.bind(orderRefundApplyQueue()).to(directExchange()).with(QUEUE_ORDER_REFUND_APPLY);
    }

    /**
     * 将order.refund.apply.dead死信队列绑定到直连交换机
     * @return 绑定关系实例
     */
    @Bean
    public Binding orderRefundApplyDeadBinding() {
        return BindingBuilder.bind(orderRefundApplyDeadQueue()).to(directExchange()).with(QUEUE_ORDER_REFUND_APPLY_DEAD);
    }

    /**
     * 将message.send队列绑定到直连交换机，路由key为message.send
     * @return 绑定关系实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Binding messageSendBinding() {
        return BindingBuilder.bind(messageSendQueue()).to(directExchange()).with(QUEUE_MESSAGE_SEND);
    }

    /**
     * 将ai.report队列绑定到直连交换机，路由key为ai.report
     * @return 绑定关系实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Binding aiReportBinding() {
        return BindingBuilder.bind(aiReportQueue()).to(directExchange()).with(QUEUE_AI_REPORT);
    }

    @Bean
    public Binding aiReportDeadBinding() {
        return BindingBuilder.bind(aiReportDeadQueue()).to(directExchange()).with(QUEUE_AI_REPORT_DEAD);
    }

    /**
     * 将notice.notification队列绑定到直连交换机，路由key为notice.notification
     * @return 绑定关系实例
     * @author: wsh
     * @date: 2026/10/08 16:22
     */
    @Bean
    public Binding noticeNotificationBinding() {
        return BindingBuilder.bind(noticeNotificationQueue())
            .to(directExchange())
            .with(QUEUE_NOTICE_NOTIFICATION);
    }

    @Bean
    public Binding noticeNotificationDeadBinding() {
        return BindingBuilder.bind(noticeNotificationDeadLetterQueue()).to(directExchange()).with(QUEUE_NOTICE_NOTIFICATION_DEAD_LETTER);
    }

    /**
     * 将complaint.process队列绑定到直连交换机，路由key为complaint.process
     * @return 绑定关系实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public Binding complaintProcessBinding() {
        return BindingBuilder.bind(complaintProcessQueue()).to(directExchange()).with(QUEUE_COMPLAINT_PROCESS);
    }

    /**
     * 将care.record.notify队列绑定到直连交换机，路由key为care.record.notify
     * @return 绑定关系实例
     */
    @Bean
    public Binding careRecordNotifyBinding() {
        return BindingBuilder.bind(careRecordNotifyQueue()).to(directExchange()).with(QUEUE_CARE_RECORD_NOTIFY);
    }

    @Bean
    public Binding careRecordNotifyDeadBinding() {
        return BindingBuilder.bind(careRecordNotifyDeadQueue()).to(directExchange()).with(QUEUE_CARE_RECORD_NOTIFY_DEAD);
    }
}
