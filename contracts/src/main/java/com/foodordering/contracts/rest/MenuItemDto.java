package com.foodordering.contracts.rest;

import java.math.BigDecimal;

/** REST contract of GET /api/menu/{id}, read by the Order Service (FR-24, read-only). */
public record MenuItemDto(
        String id,
        String name,
        String category,
        String area,
        String imageUrl,
        BigDecimal price,
        boolean available) {
}
