package com.pet.order.event;

import java.math.BigDecimal;

/**
 * 订单完成结算后发布的事件。
 *
 * @param orderId        订单 ID
 * @param merchantUserId 收款商家账号的用户 ID
 * @param orderNo        订单编号
 * @param amount         结算金额
 */
public record OrderSettledEvent(Long orderId, Long merchantUserId, String orderNo, BigDecimal amount) {
}
