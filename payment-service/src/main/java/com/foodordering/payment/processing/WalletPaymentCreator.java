package com.foodordering.payment.processing;

import com.foodordering.payment.domain.PaymentMethods;
import org.springframework.stereotype.Component;

@Component
public class WalletPaymentCreator extends PaymentCreator {

    @Override
    public String method() {
        return PaymentMethods.WALLET;
    }

    @Override
    protected PaymentProcessor createProcessor() {
        return new WalletProcessor();
    }
}
