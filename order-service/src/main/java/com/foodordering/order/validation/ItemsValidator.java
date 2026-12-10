package com.foodordering.order.validation;

import com.foodordering.order.api.PlaceOrderRequest;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** FR-7 rules 2 and 3: at least one item, and each quantity from 1 to 10. */
@Component
@Order(30)
public class ItemsValidator extends OrderValidator {

    public static final int MIN_QUANTITY = 1;
    public static final int MAX_QUANTITY = 10;

    @Override
    protected ValidationResult check(OrderContext ctx) {
        var items = ctx.getRequest().items();
        if (items == null || items.isEmpty()) {
            return ValidationResult.fail("An order must contain at least one item");
        }
        for (PlaceOrderRequest.Line line : items) {
            if (line == null || line.menuItemId() == null || line.menuItemId().isBlank()) {
                return ValidationResult.fail("Every item needs a menuItemId");
            }
            Integer q = line.quantity();
            if (q == null || q < MIN_QUANTITY || q > MAX_QUANTITY) {
                return ValidationResult.fail("Quantity for item " + line.menuItemId()
                        + " must be from " + MIN_QUANTITY + " to " + MAX_QUANTITY);
            }
        }
        return ValidationResult.ok();
    }
}
