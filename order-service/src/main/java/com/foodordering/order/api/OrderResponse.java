package com.foodordering.order.api;

import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** FR-11: an order with its current status and status history. */
public record OrderResponse(
        String orderId,
        String customerId,
        String customerName,
        OrderStatus status,
        String paymentMethod,
        String promoCode,
        List<Item> items,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal total,
        String cancellationReason,
        boolean refunded,
        Instant createdAt,
        List<HistoryEntry> history) {

    public record Item(String menuItemId, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    }

    public record HistoryEntry(OrderStatus status, Instant timestamp, String note) {
    }

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getOrderId(), o.getCustomerId(), o.getCustomerName(), o.status(),
                o.getPaymentMethod(), o.getPromoCode(),
                o.getItems().stream()
                        .map(i -> new Item(i.getMenuItemId(), i.getName(), i.getUnitPrice(), i.getQuantity(),
                                i.lineTotal()))
                        .toList(),
                o.getSubtotal(), o.getDiscount(), o.getTotal(), o.getCancellationReason(), o.isRefunded(),
                o.getCreatedAt(),
                o.getHistory().stream()
                        .map(h -> new HistoryEntry(h.getStatus(), h.getTimestamp(), h.getNote()))
                        .toList());
    }
}
