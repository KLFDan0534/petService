package com.pet.order.listener;

import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.dto.OrderSnapshotDTO;
import com.pet.order.entity.PetOrder;
import com.pet.order.event.OrderAcceptedEvent;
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
 * 订单接单通知监听器。
 * <p>
 * 业务作用：订单被分配给看护者（paid → confirmed）且事务提交后，
 * 给订单主人和接单看护者各写一条站内通知。
 * 通知正文以服务名称标识订单，不展示订单号。
 * 通知会落库（离线用户下次登录可在未读列表看到），同时在用户在线时经 SSE 实时推送。
 * <p>
 * 异常处理：任何异常只记录日志，不影响接单主流程。
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class OrderAcceptedNotifier {

    private final OrderMapper orderMapper;
    private final KeeperMapper keeperMapper;
    private final ServiceItemMapper serviceItemMapper;
    private final OrderSnapshotService orderSnapshotService;
    private final NotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderAccepted(OrderAcceptedEvent event) {
        PetOrder order;
        try {
            order = orderMapper.selectById(event.orderId());
        } catch (Exception e) {
            log.warn("订单接单通知查询订单失败，订单ID: {}", event.orderId(), e);
            return;
        }
        if (order == null) {
            return;
        }
        String serviceName = resolveServiceName(order);
        String keeperName = "";
        Long keeperUserId = null;
        if (event.keeperId() != null) {
            try {
                Keeper keeper = keeperMapper.selectById(event.keeperId());
                if (keeper != null) {
                    keeperUserId = keeper.getUser_id_wsh();
                    if (keeper.getName_wsh() != null) {
                        keeperName = keeper.getName_wsh();
                    }
                }
            } catch (Exception e) {
                log.warn("订单接单通知查询看护者失败，订单ID: {}, 看护者ID: {}",
                        event.orderId(), event.keeperId(), e);
            }
        }

        notifyOwner(order, keeperUserId, keeperName, serviceName);
        notifyKeeper(order, keeperUserId, serviceName);
    }

    private void notifyOwner(PetOrder order, Long keeperUserId, String keeperName, String serviceName) {
        if (order.getOwner_id_wsh() == null) {
            return;
        }
        try {
            Notification notification = new Notification();
            notification.setUser_id_wsh(order.getOwner_id_wsh());
            notification.setSender_id_wsh(keeperUserId);
            notification.setTitle_wsh("订单已接单");
            notification.setContent_wsh("您的「" + serviceName + "」服务已由照护师"
                    + (keeperName.isBlank() ? "" : "「" + keeperName + "」")
                    + "接单，请按时送达宠物并告知交接码。");
            notification.setType_wsh("order");
            notification.setRelated_id_wsh(order.getId_wsh());
            notification.setIs_read_wsh(0);
            notificationService.create(notification);
        } catch (Exception e) {
            log.warn("订单接单通知发送失败，订单ID: {}, 接收人: {}", order.getId_wsh(), order.getOwner_id_wsh(), e);
        }
    }

    private void notifyKeeper(PetOrder order, Long keeperUserId, String serviceName) {
        if (keeperUserId == null || keeperUserId.equals(order.getOwner_id_wsh())) {
            return;
        }
        try {
            Notification notification = new Notification();
            notification.setUser_id_wsh(keeperUserId);
            notification.setTitle_wsh("新订单已分配");
            notification.setContent_wsh("「" + serviceName
                    + "」已自动派单给您，请按时提供服务并关注订单进度。");
            notification.setType_wsh("order");
            notification.setRelated_id_wsh(order.getId_wsh());
            notification.setIs_read_wsh(0);
            notificationService.create(notification);
        } catch (Exception e) {
            log.warn("自动派单看护者通知发送失败，订单ID: {}, 接收人: {}", order.getId_wsh(), keeperUserId, e);
        }
    }

    private String resolveServiceName(PetOrder order) {
        if (order.getService_id_wsh() != null) {
            try {
                ServiceItem service = serviceItemMapper.selectById(order.getService_id_wsh());
                if (service != null && service.getName_wsh() != null && !service.getName_wsh().isBlank()) {
                    return service.getName_wsh();
                }
            } catch (Exception e) {
                log.warn("订单接单通知查询服务名称失败，订单ID: {}, 服务ID: {}",
                        order.getId_wsh(), order.getService_id_wsh(), e);
            }
        }
        try {
            Map<Long, OrderSnapshotDTO> snapshots = orderSnapshotService
                    .findDTOMapByOrderIds(Set.of(order.getId_wsh()));
            OrderSnapshotDTO snapshot = snapshots.get(order.getId_wsh());
            if (snapshot != null && snapshot.getService_snapshot_wsh() != null) {
                Object name = snapshot.getService_snapshot_wsh().get("name_wsh");
                if (name != null && !name.toString().isBlank()) {
                    return name.toString();
                }
            }
        } catch (Exception e) {
            log.warn("订单接单通知查询服务快照失败，订单ID: {}", order.getId_wsh(), e);
        }
        return "该服务";
    }
}
