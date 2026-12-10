package com.foodordering.order.discount;

import com.foodordering.order.validation.OrderContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** FR-8: 10% off with the promo code WELCOME10. */
@Component
public class PromoCodeDiscount implements DiscountStrategy {

    public static final String CODE = "WELCOME10";
    private static final BigDecimal RATE = new BigDecimal("0.10");

    @Override
    public boolean appliesTo(OrderContext ctx) {
        String code = ctx.getRequest().promoCode();
        return code != null && CODE.equalsIgnoreCase(code.trim());
    }

    @Override
    public BigDecimal discountFor(BigDecimal subtotal, OrderContext ctx) {
        return subtotal.multiply(RATE);
    }
}
