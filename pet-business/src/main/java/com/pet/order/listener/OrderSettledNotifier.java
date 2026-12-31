package com.pet.order.listener;

import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.event.OrderSettledEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 订单结算通知监听器。
 * <p>
 * 业务作用：订单完成并结算给商家且事务提交后，给商家账号写一条站内通知。
 * 异常处理：任何异常只记录日志，不影响结算主流程。
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class OrderSettledNotifier {

    private final NotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderSettled(OrderSettledEvent event) {
        try {
            if (event.merchantUserId() == null || event.amount() == null || event.amount().signum() <= 0) {
                return;
            }
            String orderLabel = event.orderNo() != null && !event.orderNo().isBlank()
                    ? event.orderNo() : String.valueOf(event.orderId());
            Notification notification = new Notification();
            notification.setUser_id_wsh(event.merchantUserId());
            notification.setTitle_wsh("订单结算到账");
            notification.setContent_wsh("订单「" + orderLabel + "」已完成结算，结算金额 ¥"
                    + event.amount().toPlainString() + " 已转入您的账户。");
            notification.setType_wsh("settlement");
            notification.setRelated_id_wsh(event.orderId());
            notification.setIs_read_wsh(0);
            notificationService.create(notification);
        } catch (Exception e) {
            log.warn("订单结算通知发送失败，订单ID: {}", event.orderId(), e);
        }
    }
}
