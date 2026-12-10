package com.foodordering.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/**
 * FR-9: a snapshot of the item's name and price when the order was placed, so later
 * menu changes do not alter existing orders.
 */
@Embeddable
public class OrderItem {

    private String menuItemId;
    private String name;

    @Column(precision = 10, scale = 2)
    private BigDecimal unitPrice;

    private int quantity;

    protected OrderItem() {
        // for JPA
    }

    public OrderItem(String menuItemId, String name, BigDecimal unitPrice, int quantity) {
        this.menuItemId = menuItemId;
        this.name = name;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public String getMenuItemId() {
        return menuItemId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }
}
