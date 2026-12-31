package com.pet.order.listener;

import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.event.OrderPaidEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 订单支付成功通知监听器。
 * <p>
 * 业务作用：用户支付订单成功且事务提交后，给订单所属商家写一条站内通知，
 * 提醒商家有新的已支付订单需要安排服务。
 * 异常处理：任何异常只记录日志，不影响支付主流程。
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class OrderPaidNotifier {

    private final MerchantMapper merchantMapper;
    private final NotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPaid(OrderPaidEvent event) {
        try {
            if (event.merchantId() == null) {
                return;
            }
            Merchant merchant = merchantMapper.selectById(event.merchantId());
            if (merchant == null || merchant.getUser_id_wsh() == null) {
                return;
            }
            String amountText = event.amount() != null ? event.amount().toPlainString() : "0.00";
            Notification notification = new Notification();
            notification.setUser_id_wsh(merchant.getUser_id_wsh());
            notification.setSender_id_wsh(event.ownerId());
            notification.setTitle_wsh("新订单已支付");
            notification.setContent_wsh("订单「" + event.orderNo() + "」已支付，金额 ¥" + amountText
                    + "，请及时安排服务。");
            notification.setType_wsh("order_paid");
            notification.setRelated_id_wsh(event.orderId());
            notification.setIs_read_wsh(0);
            notificationService.create(notification);
        } catch (Exception e) {
            log.warn("订单支付成功通知商家失败，订单ID: {}", event.orderId(), e);
        }
    }
}
