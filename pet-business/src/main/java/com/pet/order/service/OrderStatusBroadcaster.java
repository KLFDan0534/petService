package com.pet.order.service;

import lombok.RequiredArgsConstructor;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.order.dto.OrderStatusEventDTO;
import com.pet.order.entity.PetOrder;
import com.pet.sse.SseHub;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 订单状态变更的 SSE 推送适配层。
 *
 * <p>本类只保留订单域独有的东西：接收人解析（主人 / 看护者账号 / 商家账号，LinkedHashSet 去重）、
 * 事件名（{@code order-status}）、载荷结构。连接的注册、握手、按用户投递、失败清理、
 * 心跳全部委托给 {@link SseHub}。</p>
 */
@Service
@RequiredArgsConstructor
public class OrderStatusBroadcaster {

    /** 订单状态事件名固定，前端按此订阅；不得改写。 */
    private static final String EVENT_ORDER_STATUS = "order-status";

    private final SseHub sseHub;
    private final KeeperMapper keeperMapper;
    private final MerchantMapper merchantMapper;

    /** 为用户建立 SSE 连接（委托 SseHub，握手行为不变）。 */
    public SseEmitter connect(Long userId) {
        return sseHub.connect(userId);
    }

    /**
     * 广播订单状态变更给所有相关方：订单主人、看护者关联账号、商家关联账号（同一账号只推一次）。
     *
     * @param order 状态变更的订单；null 时忽略
     */
    public void broadcast(PetOrder order) {
        if (order == null) {
            return;
        }
        sseHub.sendAll(resolveRecipients(order), EVENT_ORDER_STATUS, buildPayload(order));
    }

    /** 事件载荷：字段与迁移前逐字一致（updated_at 缺失时用当前时间兜底）。 */
    private OrderStatusEventDTO buildPayload(PetOrder order) {
        OrderStatusEventDTO payload = new OrderStatusEventDTO();
        payload.setOrder_id_wsh(order.getId_wsh());
        payload.setOrder_no_wsh(order.getOrder_no_wsh());
        payload.setStatus_wsh(order.getStatus_wsh());
        payload.setUpdated_at_wsh(order.getUpdated_at_wsh() != null
                ? order.getUpdated_at_wsh() : LocalDateTime.now());
        return payload;
    }

    /**
     * 解析订单接收人：主人 + 看护者账号 + 商家账号，用 LinkedHashSet 去重（同一账号只推一次）。
     *
     * <p>该逻辑属于订单域业务规则，<b>不</b>下沉到 SseHub。</p>
     */
    private Set<Long> resolveRecipients(PetOrder order) {
        Set<Long> recipients = new LinkedHashSet<>();
        if (order.getOwner_id_wsh() != null) {
            recipients.add(order.getOwner_id_wsh());
        }
        if (order.getKeeper_id_wsh() != null) {
            Keeper keeper = keeperMapper.selectById(order.getKeeper_id_wsh());
            if (keeper != null && keeper.getUser_id_wsh() != null) {
                recipients.add(keeper.getUser_id_wsh());
            }
        }
        if (order.getMerchant_id_wsh() != null) {
            Merchant merchant = merchantMapper.selectById(order.getMerchant_id_wsh());
            if (merchant != null && merchant.getUser_id_wsh() != null) {
                recipients.add(merchant.getUser_id_wsh());
            }
        }
        return recipients;
    }
}
