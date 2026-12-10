package com.foodordering.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;

/** payment.refunded: Payment -> Order. Recorded in the order's status history. */
public record PaymentRefundedEvent(String orderId, String paymentId, BigDecimal amount, Instant occurredAt) implements OrderEvent {
}
