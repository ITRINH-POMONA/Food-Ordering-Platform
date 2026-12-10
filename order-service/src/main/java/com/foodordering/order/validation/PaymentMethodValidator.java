package com.foodordering.order.validation;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * FR-6: an order needs a payment method. Which methods exist is the Payment Service's
 * business (FR-15), so an unknown method is not refused here; Payment declines it.
 */
@Component
@Order(20)
public class PaymentMethodValidator extends OrderValidator {

    @Override
    protected ValidationResult check(OrderContext ctx) {
        String method = ctx.getRequest().paymentMethod();
        if (method == null || method.isBlank()) {
            return ValidationResult.fail("A payment method is required");
        }
        return ValidationResult.ok();
    }
}
