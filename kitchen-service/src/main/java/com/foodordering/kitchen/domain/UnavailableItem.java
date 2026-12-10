package com.foodordering.kitchen.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A menu item the kitchen currently can not make. Kept by the Kitchen Service itself,
 * so it never has to call another service to decide (FR-21, FR-24, NFR-2).
 */
@Entity
@Table(name = "unavailable_items")
public class UnavailableItem {

    @Id
    private String menuItemId;

    protected UnavailableItem() {
        // for JPA
    }

    public UnavailableItem(String menuItemId) {
        this.menuItemId = menuItemId;
    }

    public String getMenuItemId() {
        return menuItemId;
    }
}
