package com.foodordering.contracts.events;

import java.math.BigDecimal;
import java.time.Instant;

/** payment.succeeded: Payment -> Order. */
public record PaymentSucceededEvent(String orderId, String paymentId, BigDecimal amount, Instant occurredAt) implements OrderEvent {
}
