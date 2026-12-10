package com.foodordering.payment.processing;

import com.foodordering.payment.domain.Payment;

/**
 * Factory Method creator. Each subclass creates the processor for its method.
 * Adding a payment method means adding a creator and a processor (FR-15).
 */
public abstract class PaymentCreator {

    /** The method name this creator handles, e.g. CARD. */
    public abstract String method();

    /** The factory method. */
    protected abstract PaymentProcessor createProcessor();

    public PaymentResult charge(PaymentRequest request) {
        return createProcessor().charge(request);
    }

    public PaymentResult refund(Payment payment) {
        return createProcessor().refund(payment);
    }
}
