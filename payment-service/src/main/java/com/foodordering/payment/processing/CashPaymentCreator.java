package com.foodordering.payment.processing;

import com.foodordering.payment.domain.PaymentMethods;
import org.springframework.stereotype.Component;

@Component
public class CashPaymentCreator extends PaymentCreator {

    @Override
    public String method() {
        return PaymentMethods.CASH_ON_PICKUP;
    }

    @Override
    protected PaymentProcessor createProcessor() {
        return new CashOnPickupProcessor();
    }
}
