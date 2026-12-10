package com.foodordering.order.discount;

import com.foodordering.order.validation.OrderContext;

import java.math.BigDecimal;

/** Strategy (FR-8): one discount rule. */
public interface DiscountStrategy {

    boolean appliesTo(OrderContext ctx);

    /** The discount amount in USD for this subtotal. */
    BigDecimal discountFor(BigDecimal subtotal, OrderContext ctx);
}
