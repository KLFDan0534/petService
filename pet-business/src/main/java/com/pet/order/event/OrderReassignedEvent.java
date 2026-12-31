package com.pet.order.event;

/**
 * Event published when a merchant reassigns a confirmed order to another keeper.
 *
 * @param orderId          the reassigned order ID
 * @param previousKeeperId the keeper previously responsible
 * @param newKeeperId      the keeper now responsible
 * @param operatorUserId   the merchant user who performed the reassignment
 */
public record OrderReassignedEvent(Long orderId, Long previousKeeperId, Long newKeeperId, Long operatorUserId) {
}
