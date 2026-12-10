package com.foodordering.order.validation;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** FR-7 rule 1: customer details are present (A-2: a customer id comes with each request). */
@Component
@Order(10)
public class CustomerDetailsValidator extends OrderValidator {

    @Override
    protected ValidationResult check(OrderContext ctx) {
        String customerId = ctx.getRequest().customerId();
        if (customerId == null || customerId.isBlank()) {
            return ValidationResult.fail("Customer details are missing: customerId is required");
        }
        return ValidationResult.ok();
    }
}
