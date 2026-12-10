package com.foodordering.payment.processing;

import com.foodordering.payment.domain.PaymentMethods;
import org.springframework.stereotype.Component;

@Component
public class CardPaymentCreator extends PaymentCreator {

    @Override
    public String method() {
        return PaymentMethods.CARD;
    }

    @Override
    protected PaymentProcessor createProcessor() {
        return new CardProcessor();
    }
}
