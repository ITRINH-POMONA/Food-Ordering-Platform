package com.foodordering.payment.processing;

import com.foodordering.payment.domain.Payment;

/** A-4: a card payment fails when its test token is "tok_fail" (or missing) and succeeds otherwise. */
public class CardProcessor implements PaymentProcessor {

    public static final String FAILING_TOKEN = "tok_fail";

    @Override
    public PaymentResult charge(PaymentRequest request) {
        if (request.cardToken() == null || request.cardToken().isBlank()) {
            return PaymentResult.declined("Card token is missing");
        }
        if (FAILING_TOKEN.equals(request.cardToken())) {
            return PaymentResult.declined("Card declined");
        }
        return PaymentResult.ok();
    }

    @Override
    public PaymentResult refund(Payment payment) {
        return PaymentResult.ok();
    }
}
