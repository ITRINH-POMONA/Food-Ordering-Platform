package com.foodordering.contracts.events;

import java.time.Instant;
import java.util.List;

/** order.paid: Order -> Kitchen. The order is PAID and carries the items to cook. */
public record OrderPaidEvent(
        String orderId,
        String customerId,
        List<OrderLine> items,
        Instant occurredAt) implements OrderEvent {
}
