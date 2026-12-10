package com.foodordering.kitchen.domain;

import jakarta.persistence.Embeddable;

@Embeddable
public class TicketItem {

    private String menuItemId;
    private String name;
    private int quantity;

    protected TicketItem() {
        // for JPA
    }

    public TicketItem(String menuItemId, String name, int quantity) {
        this.menuItemId = menuItemId;
        this.name = name;
        this.quantity = quantity;
    }

    public String getMenuItemId() {
        return menuItemId;
    }

    public String getName() {
        return name;
    }

    public int getQuantity() {
        return quantity;
    }
}
