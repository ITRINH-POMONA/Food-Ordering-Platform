package com.foodordering.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * order.placed: Order -> Payment. A valid order was accepted and needs payment.
 *
 * @param paymentMethod CARD, WALLET or CASH_ON_PICKUP (kept as text so new methods need no contract change)
 * @param cardToken     simulated card token; "tok_fail" is declined (A-4). Null for other methods.
 */
public record OrderPlacedEvent(
        String orderId,
        String customerId,
        BigDecimal amount,
        String paymentMethod,
        String cardToken,
        Instant occurredAt) implements OrderEvent {
}
