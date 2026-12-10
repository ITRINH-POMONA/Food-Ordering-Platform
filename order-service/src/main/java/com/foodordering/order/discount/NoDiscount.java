package com.foodordering.order.discount;

import com.foodordering.order.validation.OrderContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class NoDiscount implements DiscountStrategy {

    @Override
    public boolean appliesTo(OrderContext ctx) {
        return true;
    }

    @Override
    public BigDecimal discountFor(BigDecimal subtotal, OrderContext ctx) {
        return BigDecimal.ZERO;
    }
}
