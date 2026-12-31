package com.pet.order.listener;

import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.dto.OrderSnapshotDTO;
import com.pet.order.entity.PetOrder;
import com.pet.order.event.OrderReassignedEvent;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.service.OrderSnapshotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;
import java.util.Set;

/**
 * 订单改派通知监听器。
 * <p>
 * 业务作用：商家改派订单事务提交后，通知订单主人、新看护者（订单已改派给您）和原看护者（订单已改派给他人）。
 * 通知正文以服务名称标识订单，不展示订单号；多次改派会按每次改派结果重复通知用户。
 * 通知会落库（离线用户下次登录可在未读列表看到），同时在用户在线时经 SSE 实时推送。
 * <p>
 * 异常处理：任何异常只记录日志，不影响改派主流程。
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class OrderReassignedNotifier {

    private final OrderMapper orderMapper;
    private final KeeperMapper keeperMapper;
    private final ServiceItemMapper serviceItemMapper;
    private final OrderSnapshotService orderSnapshotService;
    private final NotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderReassigned(OrderReassignedEvent event) {
        try {
            PetOrder order = orderMapper.selectById(event.orderId());
            if (order == null) {
                return;
            }
            String serviceName = resolveServiceName(order);
            Keeper newKeeper = event.newKeeperId() == null ? null : keeperMapper.selectById(event.newKeeperId());
            String newKeeperName = newKeeper != null && newKeeper.getName_wsh() != null ? newKeeper.getName_wsh() : "";
            Long newKeeperUserId = newKeeper == null ? null : newKeeper.getUser_id_wsh();

            notify(order.getOwner_id_wsh(), newKeeperUserId, "订单已改派",
                    "您的「" + serviceName + "」服务已改派给照护师"
                            + (newKeeperName.isBlank() ? "" : "「" + newKeeperName + "」")
                            + "，请知悉。",
                    "order", order.getId_wsh());

            notify(newKeeperUserId, event.operatorUserId(), "订单已改派给您",
                    "「" + serviceName + "」服务已由商家改派给您，请按时提供服务并关注订单进度。",
                    "order", order.getId_wsh());

            Keeper previousKeeper = event.previousKeeperId() == null ? null
                    : keeperMapper.selectById(event.previousKeeperId());
            Long previousKeeperUserId = previousKeeper == null ? null : previousKeeper.getUser_id_wsh();
            if (previousKeeperUserId != null && !previousKeeperUserId.equals(newKeeperUserId)) {
                notify(previousKeeperUserId, event.operatorUserId(), "订单已改派",
                        "「" + serviceName + "」服务已改派给其他照护师，您无需继续跟进。",
                        "order", order.getId_wsh());
            }
        } catch (Exception e) {
            log.warn("订单改派通知发送失败，订单ID: {}", event.orderId(), e);
        }
    }

    private String resolveServiceName(PetOrder order) {
        if (order.getService_id_wsh() != null) {
            ServiceItem service = serviceItemMapper.selectById(order.getService_id_wsh());
            if (service != null && service.getName_wsh() != null && !service.getName_wsh().isBlank()) {
                return service.getName_wsh();
            }
        }
        Map<Long, OrderSnapshotDTO> snapshots = orderSnapshotService
                .findDTOMapByOrderIds(Set.of(order.getId_wsh()));
        OrderSnapshotDTO snapshot = snapshots.get(order.getId_wsh());
        if (snapshot != null && snapshot.getService_snapshot_wsh() != null) {
            Object name = snapshot.getService_snapshot_wsh().get("name_wsh");
            if (name != null && !name.toString().isBlank()) {
                return name.toString();
            }
        }
        return "该服务";
    }

    private void notify(Long userId, Long senderId, String title, String content, String type, Long orderId) {
        if (userId == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser_id_wsh(userId);
        notification.setSender_id_wsh(senderId);
        notification.setTitle_wsh(title);
        notification.setContent_wsh(content);
        notification.setType_wsh(type);
        notification.setRelated_id_wsh(orderId);
        notification.setIs_read_wsh(0);
        notificationService.create(notification);
    }
}
