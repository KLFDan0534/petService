package com.pet.order.event;

/**
 * Event published when a paid order is assigned to a keeper (order enters CONFIRMED).
 *
 * @param orderId  the assigned order ID
 * @param keeperId the ID of the keeper who took the order
 */
public record OrderAcceptedEvent(Long orderId, Long keeperId) {
}
