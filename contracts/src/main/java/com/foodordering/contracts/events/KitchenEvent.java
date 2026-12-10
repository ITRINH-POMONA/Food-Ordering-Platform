package com.foodordering.contracts.events;

import java.time.Instant;

/**
 * Every kitchen.* event (FR-23) uses this one shape; the routing key says what happened.
 *
 * @param ticketStatus the ticket status after the change (for kitchen.cancel_refused this is
 *                     PREPARING or READY, so the order can go back to the matching state)
 * @param reason       set for kitchen.rejected, otherwise null
 */
public record KitchenEvent(
        String orderId,
        String ticketId,
        String ticketStatus,
        String reason,
        Instant occurredAt) implements OrderEvent {
}
