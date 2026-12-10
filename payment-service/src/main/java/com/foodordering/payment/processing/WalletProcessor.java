package com.foodordering.payment.processing;

import com.foodordering.payment.domain.Payment;

import java.math.BigDecimal;

/** A-4: a wallet payment fails for orders over $100. */
public class WalletProcessor implements PaymentProcessor {

    public static final BigDecimal LIMIT = new BigDecimal("100.00");

    @Override
    public PaymentResult charge(PaymentRequest request) {
        if (request.amount().compareTo(LIMIT) > 0) {
            return PaymentResult.declined("Wallet limit is $100.00");
        }
        return PaymentResult.ok();
    }

    @Override
    public PaymentResult refund(Payment payment) {
        return PaymentResult.ok();
    }
}
