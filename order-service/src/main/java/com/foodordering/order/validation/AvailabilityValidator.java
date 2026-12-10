package com.foodordering.order.validation;

import com.foodordering.contracts.rest.MenuItemDto;
import com.foodordering.order.api.PlaceOrderRequest;
import com.foodordering.order.menu.MenuClient;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * FR-7 rule 4: every item exists and is available. Reads each item from the
 * Menu Service (a read-only REST call, FR-24) and keeps it for pricing.
 */
@Component
@Order(40)
public class AvailabilityValidator extends OrderValidator {

    private final MenuClient menuClient;

    public AvailabilityValidator(MenuClient menuClient) {
        this.menuClient = menuClient;
    }

    @Override
    protected ValidationResult check(OrderContext ctx) {
        for (PlaceOrderRequest.Line line : ctx.getRequest().items()) {
            Optional<MenuItemDto> item = menuClient.getItem(line.menuItemId());
            if (item.isEmpty()) {
                return ValidationResult.fail("Menu item " + line.menuItemId() + " does not exist");
            }
            if (!item.get().available()) {
                return ValidationResult.fail("Menu item '" + item.get().name() + "' is not available");
            }
            ctx.addResolvedItem(item.get());
        }
        return ValidationResult.ok();
    }
}
