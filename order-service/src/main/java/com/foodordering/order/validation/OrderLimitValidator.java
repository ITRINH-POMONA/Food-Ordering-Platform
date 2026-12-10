package com.foodordering.order.validation;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * FR-7 rule 5: the total does not exceed $200. Validation runs before discounts
 * (Sequence_PlaceOrder), so the limit applies to the subtotal.
 */
@Component
@Order(50)
public class OrderLimitValidator extends OrderValidator {

    public static final BigDecimal LIMIT = new BigDecimal("200.00");

    @Override
    protected ValidationResult check(OrderContext ctx) {
        BigDecimal subtotal = ctx.subtotal();
        if (subtotal.compareTo(LIMIT) > 0) {
            return ValidationResult.fail("Order total $" + subtotal.setScale(2) + " exceeds the $200.00 limit");
        }
        return ValidationResult.ok();
    }
}
