package com.foodordering.menu.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/** The application's own menu item model (FR-2). No TheMealDB field names appear here. */
@Entity
@Table(name = "menu_items")
public class MenuItem {

    @Id
    private String id;

    @Column(unique = true)
    private String mealDbId;

    @Column(nullable = false)
    private String name;

    private String category;
    private String area;
    private String imageUrl;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    private boolean available = true;

    protected MenuItem() {
        // for JPA
    }

    public MenuItem(String mealDbId, String name, String category, String area, String imageUrl) {
        this.id = UUID.randomUUID().toString();
        this.mealDbId = mealDbId;
        this.name = name;
        this.category = category;
        this.area = area;
        this.imageUrl = imageUrl;
    }

    /** Copies the descriptive fields of a freshly imported item onto this stored one. */
    public void updateFrom(MenuItem imported) {
        this.name = imported.name;
        this.category = imported.category;
        this.area = imported.area;
        this.imageUrl = imported.imageUrl;
    }

    public String getId() {
        return id;
    }

    public String getMealDbId() {
        return mealDbId;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getArea() {
        return area;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
