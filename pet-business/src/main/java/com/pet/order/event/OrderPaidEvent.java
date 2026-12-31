package com.pet.order.event;

import java.math.BigDecimal;

/**
 * 订单支付成功后发布的事件。
 *
 * @param orderId    订单 ID
 * @param ownerId    支付用户 ID
 * @param merchantId 订单所属商家 ID
 * @param orderNo    订单编号
 * @param amount     支付金额
 */
public record OrderPaidEvent(Long orderId, Long ownerId, Long merchantId, String orderNo, BigDecimal amount) {
}
