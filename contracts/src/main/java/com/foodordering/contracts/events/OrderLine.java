package com.foodordering.contracts.events;

import java.math.BigDecimal;

/** One line of an order as it travels in events (price is the snapshot taken at ordering time). */
public record OrderLine(String menuItemId, String name, BigDecimal unitPrice, int quantity) {
}
