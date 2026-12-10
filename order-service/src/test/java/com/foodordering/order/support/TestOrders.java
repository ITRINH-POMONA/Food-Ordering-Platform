package com.foodordering.order.support;

import com.foodordering.contracts.rest.MenuItemDto;
import com.foodordering.order.api.PlaceOrderRequest;
import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderItem;

import java.math.BigDecimal;
import java.util.List;

public final class TestOrders {

    private TestOrders() {
    }

    public static Order newOrder() {
        return new Order("cust-1", "Ada", "CARD", null,
                List.of(new OrderItem("m1", "Chicken Handi", new BigDecimal("13.00"), 2)),
                new BigDecimal("26.00"), BigDecimal.ZERO);
    }

    public static MenuItemDto menuItem(String id, String name, String price, boolean available) {
        return new MenuItemDto(id, name, "Chicken", "Indian", null, new BigDecimal(price), available);
    }

    public static PlaceOrderRequest request(List<PlaceOrderRequest.Line> lines) {
        return new PlaceOrderRequest("cust-1", "Ada", lines, "CARD", "tok_ok", null);
    }

    public static PlaceOrderRequest.Line line(String id, Integer qty) {
        return new PlaceOrderRequest.Line(id, qty);
    }
}
