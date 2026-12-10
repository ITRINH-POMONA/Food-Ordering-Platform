package com.foodordering.contracts.events;

import java.time.Instant;

/** payment.failed: Payment -> Order. The order is cancelled with reason PAYMENT_FAILED. */
public record PaymentFailedEvent(String orderId, String reason, Instant occurredAt) implements OrderEvent {
}
