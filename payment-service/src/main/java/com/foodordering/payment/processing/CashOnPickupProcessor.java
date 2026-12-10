package com.foodordering.payment.processing;

import com.foodordering.payment.domain.Payment;

/** A-4: cash on pickup is always accepted. A refund means nothing will be collected. */
public class CashOnPickupProcessor implements PaymentProcessor {

    @Override
    public PaymentResult charge(PaymentRequest request) {
        return PaymentResult.ok();
    }

    @Override
    public PaymentResult refund(Payment payment) {
        return PaymentResult.ok();
    }
}
