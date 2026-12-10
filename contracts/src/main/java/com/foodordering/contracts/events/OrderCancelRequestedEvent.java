package com.foodordering.contracts.events;

import java.time.Instant;

/** order.cancel_requested: Order -> Kitchen. The customer wants to cancel a paid order. */
public record OrderCancelRequestedEvent(String orderId, Instant occurredAt) implements OrderEvent {
}
