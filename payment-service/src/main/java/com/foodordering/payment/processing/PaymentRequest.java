package com.foodordering.payment.processing;

import java.math.BigDecimal;

public record PaymentRequest(String orderId, BigDecimal amount, String method, String cardToken) {
}
