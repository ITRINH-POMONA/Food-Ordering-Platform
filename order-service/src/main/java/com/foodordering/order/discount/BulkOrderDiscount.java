package com.foodordering.order.discount;

import com.foodordering.order.validation.OrderContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** FR-8: 5% off when the order has five or more items (quantities are counted). */
@Component
public class BulkOrderDiscount implements DiscountStrategy {

    public static final int MIN_ITEMS = 5;
    private static final BigDecimal RATE = new BigDecimal("0.05");

    @Override
    public boolean appliesTo(OrderContext ctx) {
        return ctx.totalQuantity() >= MIN_ITEMS;
    }

    @Override
    public BigDecimal discountFor(BigDecimal subtotal, OrderContext ctx) {
        return subtotal.multiply(RATE);
    }
}
