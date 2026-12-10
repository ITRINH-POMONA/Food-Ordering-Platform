package com.foodordering.payment.processing;

import com.foodordering.payment.domain.Payment;

/** Factory Method product: charges and refunds with one payment method (all simulated, A-4). */
public interface PaymentProcessor {

    PaymentResult charge(PaymentRequest request);

    PaymentResult refund(Payment payment);
}
