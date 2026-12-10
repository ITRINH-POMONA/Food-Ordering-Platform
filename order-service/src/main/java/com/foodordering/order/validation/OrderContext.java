package com.foodordering.order.validation;

import com.foodordering.contracts.rest.MenuItemDto;
import com.foodordering.order.api.PlaceOrderRequest;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** What the validators and discount strategies work on: the request plus the menu items it refers to. */
public class OrderContext {

    private final PlaceOrderRequest request;
    private final Map<String, MenuItemDto> resolvedItems = new LinkedHashMap<>();

    public OrderContext(PlaceOrderRequest request) {
        this.request = request;
    }

    public PlaceOrderRequest getRequest() {
        return request;
    }

    public void addResolvedItem(MenuItemDto item) {
        resolvedItems.put(item.id(), item);
    }

    public MenuItemDto resolvedItem(String menuItemId) {
        return resolvedItems.get(menuItemId);
    }

    /** Sum of unit price x quantity, using the menu prices fetched during validation. */
    public BigDecimal subtotal() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (PlaceOrderRequest.Line line : request.items()) {
            MenuItemDto item = resolvedItems.get(line.menuItemId());
            if (item != null) {
                subtotal = subtotal.add(item.price().multiply(BigDecimal.valueOf(line.quantity())));
            }
        }
        return subtotal;
    }

    /** Number of items in the order, counting quantities (used by the bulk discount). */
    public int totalQuantity() {
        return request.items() == null ? 0
                : request.items().stream().mapToInt(l -> l.quantity() == null ? 0 : l.quantity()).sum();
    }
}
