package com.foodordering.payment.processing;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Finds the creator for a payment method. Every PaymentCreator bean registers
 * itself, so a new method is added without editing this class (FR-15, NFR-7).
 */
@Component
public class PaymentCreatorRegistry {

    private final Map<String, PaymentCreator> creators;

    public PaymentCreatorRegistry(List<PaymentCreator> creators) {
        this.creators = creators.stream()
                .collect(Collectors.toUnmodifiableMap(c -> c.method().toUpperCase(Locale.ROOT), Function.identity()));
    }

    public PaymentCreator creatorFor(String method) {
        PaymentCreator creator = method == null ? null : creators.get(method.trim().toUpperCase(Locale.ROOT));
        if (creator == null) {
            throw new UnsupportedPaymentMethodException(method);
        }
        return creator;
    }
}
