package com.foodordering.order.discount;

import com.foodordering.order.validation.OrderContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * FR-8: applies the largest single discount that qualifies; discounts never stack.
 * Every DiscountStrategy bean is picked up, so a new rule is a new class (NFR-7).
 */
@Component
public class DiscountSelector {

    private final List<DiscountStrategy> strategies;

    public DiscountSelector(List<DiscountStrategy> strategies) {
        this.strategies = List.copyOf(strategies);
    }

    public BigDecimal bestDiscount(OrderContext ctx) {
        BigDecimal subtotal = ctx.subtotal();
        return strategies.stream()
                .filter(s -> s.appliesTo(ctx))
                .map(s -> s.discountFor(subtotal, ctx))
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
